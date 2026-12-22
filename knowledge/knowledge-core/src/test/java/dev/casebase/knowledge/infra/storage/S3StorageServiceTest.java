package dev.casebase.knowledge.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/** The real SDK against a small HTTP server that keeps objects in memory. */
class S3StorageServiceTest {

    final Map<String, byte[]> objects = new ConcurrentHashMap<>();
    HttpServer server;
    S3Client s3;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            byte[] body = exchange.getRequestBody().readAllBytes();
            int status = 200;
            byte[] response = new byte[0];
            switch (exchange.getRequestMethod()) {
                case "PUT" -> objects.put(path, body);
                case "DELETE" -> objects.remove(path);
                default -> {
                    response = objects.getOrDefault(path, new byte[0]);
                    status = objects.containsKey(path) ? 200 : 404;
                }
            }
            exchange.sendResponseHeaders(status, response.length == 0 ? -1 : response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        s3 = S3Client.builder().endpointOverride(URI.create("http://127.0.0.1:" + server.getAddress().getPort()))
            .region(Region.US_EAST_1).credentialsProvider(AnonymousCredentialsProvider.create()).forcePathStyle(true)
            .serviceConfiguration(c -> c.chunkedEncodingEnabled(false)).build();
    }

    @AfterEach
    void stop() {
        s3.close();
        server.stop(0);
    }

    @Test
    void savesReadsAndDeletes() {
        StorageService storage = new S3StorageService(s3, "bucket");
        storage.save("cases/1.md", "content".getBytes(StandardCharsets.UTF_8), "text/markdown");

        assertThat(objects).containsOnlyKeys("/bucket/cases/1.md");
        assertThat(storage.read("cases/1.md")).asString().contains("content");
        storage.delete("cases/1.md");
        assertThat(objects).isEmpty();
    }
}
