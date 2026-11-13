package dev.streamflix.reviews;

import java.util.List;
import java.util.Map;

import com.netflix.graphql.dgs.DgsComponent;
import com.netflix.graphql.dgs.DgsData;
import com.netflix.graphql.dgs.DgsDataFetchingEnvironment;
import com.netflix.graphql.dgs.DgsEntityFetcher;
import com.netflix.graphql.dgs.DgsQuery;
import com.netflix.graphql.dgs.InputArgument;

import dev.streamflix.platform.validation.InputRules;

import dev.streamflix.reviews.Model.Rating;
import dev.streamflix.reviews.Model.Review;
import dev.streamflix.reviews.Model.Show;

@DgsComponent
public class ReviewDataFetcher {

    private final ReviewRepository reviews;
    private final RatingClient ratings;

    public ReviewDataFetcher(ReviewRepository reviews, RatingClient ratings) {
        this.reviews = reviews;
        this.ratings = ratings;
    }

    @DgsQuery
    public List<Review> latestReviews(@InputArgument Integer limit) {
        // O valor padrão (5) vem do schema; aqui só se valida o intervalo permitido.
        return reviews.latest(InputRules.requireRange("limit", limit, 1, 20));
    }

    /** O gateway envia apenas a chave {"id": ...}; este subgrafo completa o restante. */
    @DgsEntityFetcher(name = "Show")
    public Show resolveShow(Map<String, Object> representation) {
        String id = representation.get("id") instanceof String s ? s : null;
        return new Show(InputRules.requireShowId("id", id));
    }

    @DgsData(parentType = "Show", field = "reviews")
    public List<Review> reviews(DgsDataFetchingEnvironment env) {
        Show show = env.getSource();
        return reviews.findByShow(show.id());
    }

    @DgsData(parentType = "Show", field = "rating")
    public Rating rating(DgsDataFetchingEnvironment env) {
        Show show = env.getSource();
        return ratings.findRating(show.id()).orElse(null);
    }
}
