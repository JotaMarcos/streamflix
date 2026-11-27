package dev.streamflix.web.dashboard.controller;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * API do dashboard. O navegador fala só com este backend, que repassa a introspecção e as consultas aos
 * subgrafos catalog-dgs e reviews-dgs. Como a chamada é de servidor para servidor, os subgrafos não precisam de CORS.
 */
@RestController
@RequestMapping("/api/graphql")
class WebDashboardController {

    private static final Logger log = LoggerFactory.getLogger(WebDashboardController.class);

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() {
    };

    static final int MAX_QUERY_LENGTH = 10_000;

    // Chega a 9 níveis (args > type > ofType x3): o guardrail do platform-starter recusa acima de 10.
    static final String INTROSPECTION_QUERY = """
            query IntrospecaoDashboard {
              __schema {
                queryType { name }
                types {
                  kind
                  name
                  description
                  fields {
                    name
                    description
                    args { name description defaultValue type { ...Tipo } }
                    type { ...Tipo }
                  }
                  inputFields { name description defaultValue type { ...Tipo } }
                  enumValues { name description }
                  possibleTypes { name }
                }
              }
            }

            fragment Tipo on __Type {
              kind
              name
              ofType { kind name ofType { kind name ofType { kind name } } }
            }
            """;

    private final RestClient restClient;

    private final List<Subgraph> subgraphs;

    WebDashboardController(@Value("${streamflix.catalog-dgs-url:http://localhost:8081}") String catalogUrl,
            @Value("${streamflix.reviews-dgs-url:http://localhost:8082}") String reviewsUrl) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
        this.subgraphs = List.of(new Subgraph("catalog", catalogUrl), new Subgraph("reviews", reviewsUrl));
    }

    @GetMapping("/introspect")
    IntrospectionResponse introspect() {
        // Um subgrafo não espera o outro: cada chamada roda numa virtual thread, e o tempo total passa a ser o do
        // mais lento, não a soma dos dois.
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var pending = subgraphs.stream()
                    .map((subgraph) -> CompletableFuture.supplyAsync(() -> introspect(subgraph), executor))
                    .toList();
            return new IntrospectionResponse(INTROSPECTION_QUERY, pending.stream().map(CompletableFuture::join).toList());
        }
    }

    @PostMapping("/execute")
    ResponseEntity<?> execute(@RequestBody ExecuteRequest request) {
        var subgraph = subgraphs.stream().filter((candidate) -> candidate.name().equals(request.subgraph())).findFirst();
        if (subgraph.isEmpty()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Subgrafo inválido: use catalog ou reviews."));
        }
        var query = request.query();
        if (query == null || query.isBlank() || query.length() > MAX_QUERY_LENGTH) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse("A consulta deve ter entre 1 e " + MAX_QUERY_LENGTH + " caracteres."));
        }
        var target = subgraph.get();
        try {
            var response = post(target, query);
            return ResponseEntity.ok(new ExecuteResponse(target.name(), target.graphqlUrl(), response.status(),
                    response.durationMs(), response.body()));
        } catch (ResourceAccessException ex) {
            log.warn("Subgrafo {} sem resposta em {}: {}", target.name(), target.graphqlUrl(), ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ErrorResponse(
                    "Sem resposta do " + target.name() + "-dgs em " + target.graphqlUrl() + ". O serviço está no ar?"));
        }
    }

    private SubgraphSchema introspect(Subgraph subgraph) {
        try {
            var response = post(subgraph, INTROSPECTION_QUERY);
            if (response.data() instanceof Map<?, ?> data && data.get("__schema") instanceof Map<?, ?> schema) {
                var queryType = (schema.get("queryType") instanceof Map<?, ?> root) ? root.get("name") : null;
                return new SubgraphSchema(subgraph.name(), subgraph.url(), "OK", null, queryType, schema.get("types"));
            }
            if (response.hasErrorClassification("IntrospectionDisabled")) {
                return subgraph.failure("INTROSPECCAO_DESATIVADA",
                        "A introspecção está desligada neste subgrafo, que é o padrão seguro do platform-starter.");
            }
            return subgraph.failure("ERRO",
                    "Resposta sem o schema (HTTP " + response.status() + "): " + response.firstErrorMessage());
        } catch (ResourceAccessException ex) {
            log.warn("Subgrafo {} sem resposta em {}: {}", subgraph.name(), subgraph.graphqlUrl(), ex.getMessage());
            return subgraph.failure("INDISPONIVEL", "Sem resposta em " + subgraph.graphqlUrl() + ".");
        }
    }

    private SubgraphResponse post(Subgraph subgraph, String query) {
        long start = System.nanoTime();
        return restClient.post()
                .uri(subgraph.graphqlUrl())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(Map.of("query", query))
                .exchange((request, response) -> {
                    Map<String, Object> body;
                    try {
                        body = response.bodyTo(JSON_OBJECT);
                    } catch (RestClientException ex) {
                        body = null; // corpo que não é JSON, como uma página de erro em HTML
                    }
                    long durationMs = (System.nanoTime() - start) / 1_000_000;
                    return new SubgraphResponse(response.getStatusCode().value(), durationMs, body);
                });
    }

    record ExecuteRequest(String query, String subgraph) {
    }

    record ExecuteResponse(String subgraph, String url, int httpStatus, long durationMs, Map<String, Object> body) {
    }

    record ErrorResponse(String error) {
    }

    record IntrospectionResponse(String introspectionQuery, List<SubgraphSchema> subgraphs) {
    }

    record SubgraphSchema(String name, String url, String status, String message, Object queryType, Object types) {
    }

    private record Subgraph(String name, String url) {

        String graphqlUrl() {
            return url + "/graphql";
        }

        SubgraphSchema failure(String status, String message) {
            return new SubgraphSchema(name, url, status, message, null, null);
        }
    }

    private record SubgraphResponse(int status, long durationMs, Map<String, Object> body) {

        Object data() {
            return (body != null) ? body.get("data") : null;
        }

        List<?> errors() {
            return (body != null && body.get("errors") instanceof List<?> list) ? list : List.of();
        }

        boolean hasErrorClassification(String classification) {
            return errors().stream()
                    .anyMatch((error) -> error instanceof Map<?, ?> map
                            && map.get("extensions") instanceof Map<?, ?> extensions
                            && classification.equals(extensions.get("classification")));
        }

        String firstErrorMessage() {
            return errors().stream()
                    .filter(Map.class::isInstance)
                    .map((error) -> String.valueOf(((Map<?, ?>) error).get("message")))
                    .findFirst()
                    .orElse("sem mensagem de erro");
        }
    }
}
