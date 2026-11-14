package dev.streamflix.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.netflix.graphql.dgs.DgsQueryExecutor;
import com.netflix.graphql.dgs.test.EnableDgsTest;

import graphql.ExecutionResult;
import graphql.GraphQLError;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import dev.streamflix.platform.graphql.GraphQlGuardrailsConfiguration;

/**
 * Slice de teste do DGS: sobe só o motor GraphQL e os beans listados.
 * Inclui as proteções da plataforma para testar o contrato de erro.
 */
@EnableDgsTest
@SpringBootTest(classes = {ShowDataFetcher.class, ShowRepository.class, GraphQlGuardrailsConfiguration.class})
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

    @Test
    void findsShowByIdAndReturnsNullForUnknownId() {
        String title = executor.executeAndExtractJsonPath("{ show(id: \"s4\") { title } }", "data.show.title");
        assertThat(title).isEqualTo("Threads Virtuais");
        ExecutionResult missing = executor.execute("{ show(id: \"s404\") { title } }");
        assertThat(missing.getErrors()).isEmpty();
        assertThat(missing.<Map<String, Object>>getData().get("show")).isNull();
    }

    @ParameterizedTest(name = "id malicioso ou malformado [{0}]")
    @ValueSource(strings = {"1", "s1' OR '1'='1", "../../etc/passwd", "s12345678"})
    void rejectsInvalidIdWithSafeBadRequest(String id) {
        ExecutionResult result = executor.execute("query ($id: ID!) { show(id: $id) { title } }", Map.of("id", id));

        GraphQLError error = result.getErrors().getFirst();
        assertThat(error.getErrorType().toString()).isEqualTo("BAD_REQUEST");
        assertThat(error.getMessage()).isEqualTo("id deve seguir o formato s<número>, por exemplo s1.");
        assertThat(error.getExtensions()).containsEntry("field", "id");
        assertThat(error.getMessage()).doesNotContain("Exception", "at dev.");
    }

    @Test
    void rejectsScriptInjectionInGenre() {
        ExecutionResult result = executor.execute("{ shows(genre: \"<script>alert(1)</script>\") { id } }");
        assertThat(result.getErrors()).singleElement()
                .satisfies(e -> assertThat(e.getErrorType().toString()).isEqualTo("BAD_REQUEST"));
    }

    @Test
    void disablesIntrospectionOutsideTheDevProfile() {
        ExecutionResult result = executor.execute("{ __schema { types { name } } }");
        assertThat(result.getErrors().getFirst().getMessage()).contains("Introspection has been disabled");
    }

    @Test
    void blocksQueriesAboveTheComplexityLimit() {
        // 50 aliases x 5 campos = 250 pontos de complexidade, acima do limite de 200.
        String fields = java.util.stream.IntStream.rangeClosed(1, 50)
                .mapToObj(i -> "a" + i + ": shows { id title genre releaseYear }")
                .collect(java.util.stream.Collectors.joining(" "));
        ExecutionResult result = executor.execute("{ " + fields + " }");
        assertThat(result.getErrors()).isNotEmpty();
        assertThat(result.getErrors().getFirst().getMessage()).containsIgnoringCase("complexity");
    }
}
