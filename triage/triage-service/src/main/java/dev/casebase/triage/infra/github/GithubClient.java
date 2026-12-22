package dev.casebase.triage.infra.github;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GithubClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final RestClient http;

    public GithubClient(RestClient.Builder builder, GithubProperties properties) {
        this.http = builder.baseUrl(properties.url()).defaultHeader("Authorization", "Bearer " + properties.token())
            .requestFactory(ClientHttpRequestFactoryBuilder.jdk().build(HttpClientSettings.defaults()
                .withConnectTimeout(TIMEOUT).withReadTimeout(TIMEOUT)))
            .build();
    }

    private record Comment(String body) {
    }

    public boolean hasComment(String repo, String issue, String marker) {
        List<Comment> comments = http.get().uri("/repos/" + repo + "/issues/{issue}/comments?per_page=100", issue).retrieve()
            .body(new ParameterizedTypeReference<>() {
            });
        return comments.stream().anyMatch(c -> c.body() != null && c.body().contains(marker));
    }

    public void comment(String repo, String issue, String body) {
        http.post().uri("/repos/" + repo + "/issues/{issue}/comments", issue).contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("body", body)).retrieve().toBodilessEntity();
    }
}
