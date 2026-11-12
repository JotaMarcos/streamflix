package dev.streamflix.reviews;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicInteger;

import dev.streamflix.ratings.grpc.GetRatingRequest;
import dev.streamflix.ratings.grpc.RatingReply;
import dev.streamflix.ratings.grpc.RatingServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Verifica as regras de resiliência contra um servidor gRPC real em processo. */
class RatingClientTest {

    private Server server;
    private ManagedChannel channel;

    private RatingClient clientFor(RatingServiceGrpc.RatingServiceImplBase impl) throws Exception {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).directExecutor().addService(impl).build().start();
        channel = InProcessChannelBuilder.forName(name).directExecutor().build();
        return new RatingClient(RatingServiceGrpc.newBlockingStub(channel));
    }

    @AfterEach
    void tearDown() {
        channel.shutdownNow();
        server.shutdownNow();
    }

    @Test
    void retriesOnceOnTransientFailure() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        RatingClient client = clientFor(new RatingServiceGrpc.RatingServiceImplBase() {
            @Override
            public void getRating(GetRatingRequest req, StreamObserver<RatingReply> out) {
                if (calls.incrementAndGet() == 1) {
                    out.onError(Status.UNAVAILABLE.asRuntimeException());
                    return;
                }
                out.onNext(RatingReply.newBuilder().setAverage(4.2).setVotes(10).build());
                out.onCompleted();
            }
        });

        assertThat(client.findRating("s1")).hasValueSatisfying(r -> assertThat(r.average()).isEqualTo(4.2));
        assertThat(calls).hasValue(2);
    }

    @Test
    void doesNotRetryBusinessErrors() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        RatingClient client = clientFor(new RatingServiceGrpc.RatingServiceImplBase() {
            @Override
            public void getRating(GetRatingRequest req, StreamObserver<RatingReply> out) {
                calls.incrementAndGet();
                out.onError(Status.NOT_FOUND.asRuntimeException());
            }
        });

        assertThat(client.findRating("x")).isEmpty();
        assertThat(calls).hasValue(1);
    }
}
