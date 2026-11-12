package dev.streamflix.reviews;

import java.util.List;

import org.springframework.stereotype.Repository;

import dev.streamflix.reviews.Model.Review;

@Repository
public class ReviewRepository {

    private final List<Review> reviews = List.of(
            new Review("s1", "ana.dev", 5, "Fotografia impecável."),
            new Review("s1", "joao.ops", 4, "Roteiro denso, vale a maratona."),
            new Review("s2", "carla.sre", 5, "Nenhuma pausa, literalmente."),
            new Review("s3", "pedro.qa", 3, "Divertido, mas o deploy falha no fim."));

    public List<Review> findByShow(String showId) {
        return reviews.stream().filter(r -> r.showId().equals(showId)).toList();
    }

    public List<Review> latest(int limit) {
        return reviews.reversed().stream().limit(limit).toList();
    }
}
