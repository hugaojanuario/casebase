package dev.casebase.triage.infra.knowledge;

import java.util.List;
import java.util.UUID;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@Retry(name = "knowledge")
@CircuitBreaker(name = "knowledge")
public class KnowledgeClient {

    /** The query travels in the URL, and servers limit its size. The beginning of a ticket says the most. */
    private static final int MAX_QUERY = 1000;

    private final RestClient http;

    public KnowledgeClient(RestClient.Builder builder, KnowledgeProperties properties) {
        this.http = builder.baseUrl(properties.url()).defaultHeader("X-API-Key", properties.apiKey())
            .requestFactory(ClientHttpRequestFactoryBuilder.detect().build(HttpClientSettings.defaults()
                .withConnectTimeout(properties.timeout()).withReadTimeout(properties.timeout())))
            .build();
    }

    public List<CaseHit> searchCases(String text, int limit) {
        return http.get().uri("/cases/search?q={q}&limit={limit}", query(text), limit).retrieve()
            .body(new ParameterizedTypeReference<>() {
            });
    }

    public CaseDetail getCase(UUID id) {
        return http.get().uri("/cases/{id}", id).retrieve().body(CaseDetail.class);
    }

    public List<CodeHit> searchCode(String text, String repo, int limit) {
        return http.get().uri(b -> {
            b.path("/code-files/search").queryParam("q", "{q}").queryParam("limit", limit);
            return repo == null ? b.build(query(text)) : b.queryParam("repo", "{repo}").build(query(text), repo);
        }).retrieve().body(new ParameterizedTypeReference<>() {
        });
    }

    private static String query(String text) {
        return text.length() > MAX_QUERY ? text.substring(0, MAX_QUERY) : text;
    }
}
