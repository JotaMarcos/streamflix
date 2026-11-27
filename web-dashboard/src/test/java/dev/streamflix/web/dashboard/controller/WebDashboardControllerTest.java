package dev.streamflix.web.dashboard.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import dev.streamflix.web.dashboard.controller.WebDashboardController.ErrorResponse;
import dev.streamflix.web.dashboard.controller.WebDashboardController.ExecuteRequest;
import dev.streamflix.web.dashboard.controller.WebDashboardController.ExecuteResponse;
import dev.streamflix.web.dashboard.controller.WebDashboardController.SubgraphSchema;

class WebDashboardControllerTest {

    private static final String SCHEMA = """
            {"data":{"__schema":{"queryType":{"name":"Query"},"types":[{"kind":"OBJECT","name":"Show"}]}}}""";

    private static final String INTROSPECTION_DISABLED = """
            {"errors":[{"message":"Introspection has been disabled for this request",\
            "extensions":{"classification":"IntrospectionDisabled"}}]}""";

    private final StubSubgraphs subgraphs = new StubSubgraphs();

    private WebDashboardController controller;

    @BeforeEach
    void startSubgraphs() throws IOException {
        subgraphs.start();
        controller = new WebDashboardController(subgraphs.url("catalog"), subgraphs.url("reviews"));
    }

    @AfterEach
    void stopSubgraphs() {
        subgraphs.stop();
    }

    @Test
    void reportsTheSchemaOfEachSubgraphSeparately() {
        subgraphs.replyJson("catalog", 200, SCHEMA);
        subgraphs.replyJson("reviews", 200, INTROSPECTION_DISABLED);

        var response = controller.introspect();

        assertThat(response.introspectionQuery()).contains("__schema");
        assertThat(response.subgraphs()).extracting(SubgraphSchema::name).containsExactly("catalog", "reviews");
        var catalog = response.subgraphs().get(0);
        assertThat(catalog.status()).isEqualTo("OK");
        assertThat(catalog.queryType()).isEqualTo("Query");
        assertThat((List<?>) catalog.types()).hasSize(1);
        var reviews = response.subgraphs().get(1);
        assertThat(reviews.status()).isEqualTo("INTROSPECCAO_DESATIVADA");
        assertThat(reviews.message()).contains("platform-starter");
        assertThat(reviews.types()).isNull();
    }

    // Desempenho: com os subgrafos chamados em paralelo, a aba Esquemas espera o mais lento, não a soma dos dois.
    @Test
    void introspectsBothSubgraphsAtTheSameTime() {
        subgraphs.replyJson("catalog", 200, SCHEMA);
        subgraphs.replyJson("reviews", 200, SCHEMA);
        subgraphs.requireConcurrentRequests(2, Duration.ofSeconds(3));

        var response = controller.introspect();

        assertThat(subgraphs.requestsOverlapped()).as("os dois subgrafos receberam o pedido ao mesmo tempo").isTrue();
        assertThat(response.subgraphs()).extracting(SubgraphSchema::status).containsExactly("OK", "OK");
    }

    @Test
    void reportsASubgraphThatDoesNotAnswer() throws IOException {
        subgraphs.replyJson("catalog", 200, SCHEMA);
        var halfOffline = new WebDashboardController(subgraphs.url("catalog"), closedPortUrl());

        var reviews = halfOffline.introspect().subgraphs().get(1);

        assertThat(reviews.status()).isEqualTo("INDISPONIVEL");
        assertThat(reviews.message()).startsWith("Sem resposta em http://127.0.0.1:");
    }

    @Test
    void reportsOtherErrorsWithTheHttpStatusAndTheFirstMessage() {
        subgraphs.replyJson("catalog", 400, """
                {"errors":[{"message":"Requisição inválida"},{"message":"segunda"}]}""");
        subgraphs.replyJson("reviews", 200, SCHEMA);

        var catalog = controller.introspect().subgraphs().get(0);

        assertThat(catalog.status()).isEqualTo("ERRO");
        assertThat(catalog.message()).contains("HTTP 400").contains("Requisição inválida").doesNotContain("segunda");
    }

    @Test
    void forwardsTheQueryAsJsonAndWrapsTheSubgraphAnswer() {
        subgraphs.replyJson("reviews", 200, """
                {"data":{"latestReviews":[{"stars":5}]}}""");

        var response = controller.execute(new ExecuteRequest("query { latestReviews { stars } }", "reviews"));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        var body = (ExecuteResponse) response.getBody();
        assertThat(body.subgraph()).isEqualTo("reviews");
        assertThat(body.url()).isEqualTo(subgraphs.url("reviews") + "/graphql");
        assertThat(body.httpStatus()).isEqualTo(200);
        assertThat(body.durationMs()).isNotNegative();
        assertThat(body.body()).containsKey("data");
        var received = subgraphs.received().get(0);
        assertThat(received.contentType()).startsWith("application/json");
        assertThat(received.body()).contains("latestReviews");
    }

    @Test
    void keepsTheSubgraphStatusWhenTheBodyIsNotJson() {
        subgraphs.reply("catalog", 500, "text/html", "<h1>Erro interno</h1>");

        var body = (ExecuteResponse) controller.execute(new ExecuteRequest("{ shows { id } }", "catalog")).getBody();

        assertThat(body.httpStatus()).isEqualTo(500);
        assertThat(body.body()).isNull();
    }

    // Lista de permissão: o navegador escolhe um nome, nunca um endereço.
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ratings", "CATALOG", "http://localhost:9090"})
    void rejectsSubgraphsOutsideTheAllowList(String subgraph) {
        var response = controller.execute(new ExecuteRequest("{ shows { id } }", subgraph));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(((ErrorResponse) response.getBody()).error()).contains("catalog ou reviews");
        assertThat(subgraphs.received()).isEmpty();
    }

    @Test
    void rejectsBlankAndOversizedQueries() {
        var oversized = "{ shows { id } }" + " ".repeat(WebDashboardController.MAX_QUERY_LENGTH);

        for (var query : new String[] {null, "   ", oversized}) {
            var response = controller.execute(new ExecuteRequest(query, "catalog"));

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(((ErrorResponse) response.getBody()).error()).contains("entre 1 e 10000 caracteres");
        }
        assertThat(subgraphs.received()).isEmpty();
    }

    @Test
    void answersBadGatewayWhenTheSubgraphDoesNotAnswer() throws IOException {
        var offline = new WebDashboardController(closedPortUrl(), subgraphs.url("reviews"));

        var response = offline.execute(new ExecuteRequest("{ shows { id } }", "catalog"));

        assertThat(response.getStatusCode().value()).isEqualTo(502);
        assertThat(((ErrorResponse) response.getBody()).error()).startsWith("Sem resposta do catalog-dgs em");
    }

    private static String closedPortUrl() throws IOException {
        try (var socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            return "http://127.0.0.1:" + socket.getLocalPort();
        }
    }
}
