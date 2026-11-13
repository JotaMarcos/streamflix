package dev.streamflix.ratings;

import dev.streamflix.ratings.grpc.GetRatingRequest;
import dev.streamflix.ratings.grpc.RatingReply;
import dev.streamflix.ratings.grpc.RatingServiceGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;

import org.springframework.stereotype.Service;

import dev.streamflix.platform.validation.InputRules;
import dev.streamflix.platform.validation.InvalidInputException;

/** Qualquer bean BindableService é registrado automaticamente no servidor gRPC do Spring Boot. */
@Service
public class RatingGrpcService extends RatingServiceGrpc.RatingServiceImplBase {

    private final RatingStore store;

    public RatingGrpcService(RatingStore store) {
        this.store = store;
    }

    @Override
    public void getRating(GetRatingRequest request, StreamObserver<RatingReply> responseObserver) {
        try {
            InputRules.requireShowId("show_id", request.getShowId());
        } catch (InvalidInputException e) {
            // Erro do dado: o cliente não deve tentar de novo (ver RatingClient).
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());
            return;
        }
        store.find(request.getShowId()).ifPresentOrElse(
                rating -> {
                    responseObserver.onNext(RatingReply.newBuilder()
                            .setShowId(request.getShowId())
                            .setAverage(rating.average())
                            .setVotes(rating.votes())
                            .build());
                    responseObserver.onCompleted();
                },
                () -> responseObserver.onError(Status.NOT_FOUND
                        .withDescription("Título sem avaliações: " + request.getShowId())
                        .asRuntimeException()));
    }
}
