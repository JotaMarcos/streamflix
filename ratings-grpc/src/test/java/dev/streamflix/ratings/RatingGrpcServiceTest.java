package dev.streamflix.ratings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.streamflix.ratings.grpc.GetRatingRequest;
import dev.streamflix.ratings.grpc.RatingServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Teste de contrato em processo: exercita o protocolo gRPC real sem abrir portas. */
class RatingGrpcServiceTest {

    private Server server;
    private ManagedChannel channel;
    private RatingServiceGrpc.RatingServiceBlockingStub stub;

    @BeforeEach
    void setUp() throws Exception {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).directExecutor()
                .addService(new RatingGrpcService(new RatingStore())).build().start();
        channel = InProcessChannelBuilder.forName(name).directExecutor().build();
        stub = RatingServiceGrpc.newBlockingStub(channel);
    }

    @AfterEach
    void tearDown() {
        channel.shutdownNow();
        server.shutdownNow();
    }

    @Test
    void returnsRatingForKnownShow() {
        var reply = stub.getRating(GetRatingRequest.newBuilder().setShowId("s1").build());
        assertThat(reply.getAverage()).isEqualTo(4.8);
        assertThat(reply.getVotes()).isEqualTo(15_230);
    }

    @Test
    void returnsNotFoundForUnknownShow() {
        // "s999" é válido no formato, mas não existe: erro de negócio, não de entrada.
        assertThatThrownBy(() -> stub.getRating(GetRatingRequest.newBuilder().setShowId("s999").build()))
                .isInstanceOf(StatusRuntimeException.class)
                .extracting(e -> ((StatusRuntimeException) e).getStatus().getCode())
                .isEqualTo(Status.Code.NOT_FOUND);
    }

    @ParameterizedTest(name = "show_id inválido [{0}]")
    @ValueSource(strings = {"", "x", "s1;DROP", "s12345678"})
    void rejectsMalformedIdsAsInvalidArgument(String id) {
        assertThatThrownBy(() -> stub.getRating(GetRatingRequest.newBuilder().setShowId(id).build()))
                .isInstanceOf(StatusRuntimeException.class)
                .extracting(e -> ((StatusRuntimeException) e).getStatus().getCode())
                .isEqualTo(Status.Code.INVALID_ARGUMENT);
    }
}
