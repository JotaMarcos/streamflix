package dev.streamflix.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.netflix.graphql.dgs.DgsQueryExecutor;
import com.netflix.graphql.dgs.test.EnableDgsTest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Slice de teste do DGS: sobe só o motor GraphQL e os beans listados,
 * em vez do contexto completo da aplicação.
 */
@EnableDgsTest
@SpringBootTest(classes = {ShowDataFetcher.class, ShowRepository.class})
class ShowDataFetcherTest {

    @Autowired
    DgsQueryExecutor executor;

    @Test
    void filtersShowsByGenre() {
        List<String> titles = executor.executeAndExtractJsonPath(
                "{ shows(genre: \"Drama\") { title } }", "data.shows[*].title");
        assertThat(titles).containsExactly("Código Amazônia");
    }

    @Test
    void resolvesFederatedEntityByKey() {
        String query = """
                query ($r: [_Any!]!) { _entities(representations: $r) { ... on Show { title releaseYear } } }
                """;
        Map<String, Object> vars = Map.of("r", List.of(Map.of("__typename", "Show", "id", "s2")));
        String title = executor.executeAndExtractJsonPath(query, "data._entities[0].title", vars);
        assertThat(title).isEqualTo("Latência Zero");
    }
}
