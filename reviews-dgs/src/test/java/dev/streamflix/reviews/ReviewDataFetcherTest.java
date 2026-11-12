package dev.streamflix.reviews;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.netflix.graphql.dgs.DgsQueryExecutor;
import com.netflix.graphql.dgs.test.EnableDgsTest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import dev.streamflix.reviews.Model.Rating;

@EnableDgsTest
@SpringBootTest(classes = {ReviewDataFetcher.class, ReviewRepository.class})
class ReviewDataFetcherTest {

    private static final String ENTITY_QUERY = """
            query ($r: [_Any!]!) {
              _entities(representations: $r) {
                ... on Show { id reviews { author stars } rating { average votes } }
              }
            }
            """;

    @Autowired
    DgsQueryExecutor executor;

    @MockitoBean
    RatingClient ratingClient;

    private Map<String, Object> show(String id) {
        return Map.of("r", List.of(Map.of("__typename", "Show", "id", id)));
    }

    @Test
    void extendsShowWithReviewsAndRating() {
        given(ratingClient.findRating("s1")).willReturn(Optional.of(new Rating(4.8, 15_230)));

        List<String> authors = executor.executeAndExtractJsonPath(
                ENTITY_QUERY, "data._entities[0].reviews[*].author", show("s1"));
        Double average = executor.executeAndExtractJsonPath(
                ENTITY_QUERY, "data._entities[0].rating.average", show("s1"));

        assertThat(authors).containsExactly("ana.dev", "joao.ops");
        assertThat(average).isEqualTo(4.8);
    }

    @Test
    @SuppressWarnings("unchecked")
    void degradesGracefullyWhenRatingsAreUnavailable() {
        given(ratingClient.findRating(anyString())).willReturn(Optional.empty());

        var result = executor.execute(ENTITY_QUERY, show("s2"));

        assertThat(result.getErrors()).isEmpty();
        Map<String, Object> entity = ((Map<String, List<Map<String, Object>>>) result.getData())
                .get("_entities").getFirst();
        assertThat(entity.get("rating")).isNull();
        assertThat((List<?>) entity.get("reviews")).hasSize(1);
    }
}
