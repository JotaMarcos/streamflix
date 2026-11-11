package dev.streamflix.ratings;

import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

/** Armazenamento em memória: suficiente para o laboratório, substituível por banco real. */
@Component
public class RatingStore {

    public record Rating(double average, int votes) {}

    private final Map<String, Rating> ratings = Map.of(
            "s1", new Rating(4.8, 15_230),
            "s2", new Rating(4.5, 9_870),
            "s3", new Rating(4.1, 3_412),
            "s4", new Rating(4.6, 7_005));

    public Optional<Rating> find(String showId) {
        return Optional.ofNullable(ratings.get(showId));
    }
}
