package dev.streamflix.reviews;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.netflix.graphql.dgs.DgsQueryExecutor;
import com.netflix.graphql.dgs.test.EnableDgsTest;

import graphql.ExecutionResult;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import dev.streamflix.platform.graphql.GraphQlGuardrailsConfiguration;

/** RN-01 aplicada à API: valor-limite do argumento limit (válidos 1 e 20; inválidos 0 e 21). */
@EnableDgsTest
@SpringBootTest(classes = {ReviewDataFetcher.class, ReviewRepository.class, GraphQlGuardrailsConfiguration.class})
class LatestReviewsLimitTest {

    private static final String QUERY = "query ($n: Int) { latestReviews(limit: $n) { author } }";

    @Autowired
    DgsQueryExecutor executor;

    @MockitoBean
    RatingClient ratingClient;

    @ParameterizedTest(name = "CT limite={0}: {1} resenhas")
    @CsvSource({"1, 1", "4, 4", "20, 4"})
    void acceptsLimitsOnAndInsideTheBoundaries(int limit, int expected) {
        List<String> authors = executor.executeAndExtractJsonPath(QUERY, "data.latestReviews[*].author", Map.of("n", limit));
        assertThat(authors).hasSize(expected);
    }

    @ParameterizedTest(name = "CT limite inválido={0}")
    @ValueSource(ints = {-1, 0, 21, 10_000})
    void rejectsLimitsOutsideTheBoundaries(int limit) {
        ExecutionResult result = executor.execute(QUERY, Map.of("n", limit));
        assertThat(result.getErrors()).singleElement().satisfies(e -> {
            assertThat(e.getErrorType().toString()).isEqualTo("BAD_REQUEST");
            assertThat(e.getMessage()).isEqualTo("limit deve estar entre 1 e 20.");
        });
    }
}
