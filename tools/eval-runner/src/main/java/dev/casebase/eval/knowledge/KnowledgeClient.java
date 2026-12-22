package dev.casebase.eval.knowledge;

import java.util.List;

import dev.casebase.eval.EvalProperties;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class KnowledgeClient {

    private final RestClient http;

    public KnowledgeClient(RestClient.Builder builder, EvalProperties properties) {
        this.http = builder.baseUrl(properties.knowledgeUrl()).defaultHeader("X-API-Key", properties.apiKey()).build();
    }

    public List<CaseHit> searchCases(String query, String mode, int limit) {
        return http.get().uri("/cases/search?q={q}&mode={mode}&limit={limit}", query, mode, limit).retrieve()
            .body(new ParameterizedTypeReference<>() {
            });
    }

    public record CaseHit(String externalRef, String title) {
    }
}
