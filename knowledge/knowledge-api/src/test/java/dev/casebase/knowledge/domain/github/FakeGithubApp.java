package dev.casebase.knowledge.domain.github;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/** Answers like the GitHub API, and refuses a request that is not signed with the key it gave. */
class FakeGithubApp {

    private static final int PKCS8_PREFIX = 26;

    final List<String> tokenRequests = new CopyOnWriteArrayList<>();
    private final HttpServer server;
    private final KeyPair keys;

    FakeGithubApp() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            keys = generator.generateKeyPair();
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/", this::handle);
        server.start();
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String authorization = exchange.getRequestHeaders().getFirst("Authorization");
        String request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (path.equals("/app-manifests/good/conversions")) {
            answer(exchange, 201, "{\"id\":42,\"slug\":\"casebase-x\",\"owner\":{\"login\":\"ana\"},\"pem\":\"" + pkcs1() + "\"}");
        } else if (path.startsWith("/app-manifests/")) {
            answer(exchange, 404, "{}");
        } else if (path.equals("/installation/repositories")) {
            boolean allowed = "Bearer installation-7".equals(authorization);
            answer(exchange, allowed ? 200 : 401, "{\"total_count\":2,\"repositories\":["
                + "{\"full_name\":\"acme/secret\",\"private\":true,\"archived\":false},"
                + "{\"full_name\":\"acme/open\",\"private\":false,\"archived\":false}]}");
        } else if (!signed(authorization)) {
            answer(exchange, 401, "{}");
        } else if (path.equals("/app/installations")) {
            answer(exchange, 200, "[{\"id\":7,\"account\":{\"login\":\"acme\"},\"suspended_at\":null},"
                + "{\"id\":8,\"account\":{\"login\":\"old\"},\"suspended_at\":\"2026-01-01T00:00:00Z\"}]");
        } else if (path.equals("/repos/acme/secret/installation")) {
            answer(exchange, 200, "{\"id\":7,\"account\":{\"login\":\"acme\"},\"suspended_at\":null}");
        } else if (path.startsWith("/app/installations/")) {
            tokenRequests.add(request);
            answer(exchange, 201, "{\"token\":\"installation-" + path.split("/")[3] + "\"}");
        } else {
            answer(exchange, 404, "{}");
        }
    }

    private boolean signed(String authorization) {
        try {
            String[] jwt = authorization.replace("Bearer ", "").split("\\.");
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(keys.getPublic());
            signature.update((jwt[0] + "." + jwt[1]).getBytes(StandardCharsets.US_ASCII));
            return signature.verify(Base64.getUrlDecoder().decode(jwt[2]))
                && new String(Base64.getUrlDecoder().decode(jwt[1]), StandardCharsets.UTF_8).contains("\"iss\":\"42\"");
        } catch (GeneralSecurityException | RuntimeException e) {
            return false;
        }
    }

    /** The format that GitHub sends, which is the inner part of what Java writes. */
    private String pkcs1() {
        byte[] pkcs8 = keys.getPrivate().getEncoded();
        return "-----BEGIN RSA PRIVATE KEY-----\\n"
            + Base64.getEncoder().encodeToString(Arrays.copyOfRange(pkcs8, PKCS8_PREFIX, pkcs8.length))
            + "\\n-----END RSA PRIVATE KEY-----\\n";
    }

    private static void answer(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
