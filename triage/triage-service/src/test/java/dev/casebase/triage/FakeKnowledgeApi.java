package dev.casebase.triage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.HttpServer;

/** Answers like knowledge-api, over real HTTP. */
public class FakeKnowledgeApi {

    static final String CASE_ID = "6f1f4a0e-0000-4000-8000-000000000001";

    private final HttpServer server;
    private final AtomicInteger failures = new AtomicInteger();

    public FakeKnowledgeApi() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        route("/cases/search", """
            [{"id":"%s","externalRef":"acme/shop#1","title":"Export fails","stack":["JAVA"],"summary":"s",
              "filesChanged":["src/Exporter.java","src/Address.java"],"score":0.03},
             {"id":"6f1f4a0e-0000-4000-8000-000000000002","externalRef":"acme/web#2","title":"Button","stack":["ANGULAR"],
              "summary":"s","filesChanged":["button.ts"],"score":0.02}]""".formatted(CASE_ID));
        route("/cases/" + CASE_ID, """
            {"id":"%s","title":"Export fails","symptom":"Error {500} in the export","solution":"Check the address",
             "filesChanged":["src/Exporter.java"]}""".formatted(CASE_ID));
        route("/code-files/search", """
            [{"repo":"acme/shop","path":"src/ExportJob.java","language":"java","summary":null,"score":0.01}]""");
        server.createContext("/access-keys/me", exchange -> {
            boolean known = "cb_ana".equals(exchange.getRequestHeaders().getFirst("X-API-Key"));
            byte[] body = (known ? "{\"name\":\"Ana\",\"admin\":false}" : "{}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(known ? 200 : 401, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public void failNext(int requests) {
        failures.set(requests);
    }

    private void route(String path, String json) {
        server.createContext(path, exchange -> {
            boolean fail = failures.getAndUpdate(n -> Math.max(0, n - 1)) > 0;
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(fail ? 503 : 200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }
}
