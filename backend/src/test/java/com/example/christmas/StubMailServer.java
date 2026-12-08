package com.example.christmas;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Stands in for the Lettr API so tests exercise the real HTTP client and JSON payload. */
final class StubMailServer {

    record Received(String method, String path, Map<String, String> headers, String body) {
    }

    private static final ObjectMapper JSON = new ObjectMapper();

    private final HttpServer server;
    private volatile boolean echoRequestInErrors;
    private final ConcurrentLinkedQueue<Received> received = new ConcurrentLinkedQueue<>();
    private volatile int responseStatus = 200;
    private volatile String responseBody = "{\"message\":\"Email queued for delivery.\",\"data\":{\"request_id\":\"req-1\",\"accepted\":1,\"rejected\":0}}";

    StubMailServer() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException failure) {
            throw new IllegalStateException("Could not start the stub mail server", failure);
        }
        server.createContext("/", exchange -> {
            String body;
            try (InputStream in = exchange.getRequestBody()) {
                body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            Map<String, String> headers = new HashMap<>();
            exchange.getRequestHeaders().forEach((name, values) ->
                    headers.put(name.toLowerCase(), String.join(",", values)));
            received.add(new Received(exchange.getRequestMethod(), exchange.getRequestURI().getPath(), headers, body));

            String payloadText = responseBody;
            if (echoRequestInErrors) {
                // Mimics a provider that quotes the offending request field back in its errors.
                try {
                    String quoted = JSON.readTree(body).path("text").asText(body);
                    payloadText = JSON.writeValueAsString(Map.of(
                            "message", "Validation failed.",
                            "error_code", "validation_error",
                            "errors", Map.of("html", List.of(quoted))));
                } catch (Exception failure) {
                    throw new IllegalStateException(failure);
                }
            }
            byte[] payload = payloadText.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
    }

    String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/api";
    }

    void echoRequestInErrors(boolean echo) {
        this.echoRequestInErrors = echo;
    }

    void respondWith(int status, String body) {
        this.responseStatus = status;
        this.responseBody = body;
    }

    List<Received> received() {
        return List.copyOf(received);
    }

    void clear() {
        received.clear();
        echoRequestInErrors(false);
        respondWith(200, "{\"message\":\"Email queued for delivery.\",\"data\":{\"request_id\":\"req-1\",\"accepted\":1,\"rejected\":0}}");
    }

    void stop() {
        server.stop(0);
    }
}
