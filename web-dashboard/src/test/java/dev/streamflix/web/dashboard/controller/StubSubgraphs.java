package dev.streamflix.web.dashboard.controller;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/** Subgrafos falsos num servidor HTTP real, em processo: cada teste define o que catalog e reviews respondem. */
final class StubSubgraphs {

    record Reply(int status, String contentType, String body) {
    }

    record Received(String subgraph, String contentType, String body) {
    }

    private final Map<String, Reply> replies = new ConcurrentHashMap<>();

    private final List<Received> received = new CopyOnWriteArrayList<>();

    private HttpServer server;

    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        for (var name : List.of("catalog", "reviews")) {
            server.createContext("/" + name + "/graphql", (exchange) -> answer(name, exchange));
        }
        server.start();
    }

    void stop() {
        server.stop(0);
    }

    String url(String subgraph) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/" + subgraph;
    }

    void replyJson(String subgraph, int status, String body) {
        reply(subgraph, status, "application/json", body);
    }

    void reply(String subgraph, int status, String contentType, String body) {
        replies.put(subgraph, new Reply(status, contentType, body));
    }

    List<Received> received() {
        return received;
    }

    private void answer(String subgraph, HttpExchange exchange) throws IOException {
        var requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        received.add(new Received(subgraph, exchange.getRequestHeaders().getFirst("Content-Type"), requestBody));
        var reply = replies.getOrDefault(subgraph, new Reply(404, "text/plain", "sem resposta configurada"));
        var bytes = reply.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", reply.contentType());
        exchange.sendResponseHeaders(reply.status(), bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
