package dev.streamflix.reviews;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import dev.streamflix.ratings.grpc.GetRatingRequest;
import dev.streamflix.ratings.grpc.RatingServiceGrpc.RatingServiceBlockingStub;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import dev.streamflix.reviews.Model.Rating;

/**
 * Cliente gRPC com as três regras de ouro de IPC em alto volume:
 * prazo curto (deadline), nova tentativa só para falha transitória e degradação elegante.
 */
@Component
public class RatingClient {

    private static final Logger log = LoggerFactory.getLogger(RatingClient.class);
    private static final long DEADLINE_MS = 300;
    private static final int MAX_ATTEMPTS = 2;

    private final RatingServiceBlockingStub stub;

    public RatingClient(RatingServiceBlockingStub stub) {
        this.stub = stub;
    }

    public Optional<Rating> findRating(String showId) {
        var request = GetRatingRequest.newBuilder().setShowId(showId).build();
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                var reply = stub.withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS).getRating(request);
                return Optional.of(new Rating(reply.getAverage(), reply.getVotes()));
            } catch (StatusRuntimeException e) {
                Status.Code code = e.getStatus().getCode();
                if (code == Status.Code.NOT_FOUND || code == Status.Code.INVALID_ARGUMENT) {
                    return Optional.empty();
                }
                boolean transientFailure = code == Status.Code.UNAVAILABLE || code == Status.Code.DEADLINE_EXCEEDED;
                if (!transientFailure || attempt == MAX_ATTEMPTS) {
                    log.warn("Nota indisponível para {} ({}); resposta segue sem o campo.", showId, code);
                    return Optional.empty();
                }
            }
        }
        return Optional.empty();
    }
}
