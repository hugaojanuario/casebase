package dev.casebase.knowledge.infra.github;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** What casebase needs of the GitHub API to read repositories through a GitHub App. */
@Component
public class GithubAppClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(15);
    private static final int PAGE = 100;
    private static final int MAX_PAGES = 30;

    public record Account(String login) {
    }

    public record NewApp(long id, String slug, Account owner, String pem) {
    }

    public record Installation(long id, Account account, @JsonProperty("suspended_at") String suspendedAt) {
    }

    public record Repo(@JsonProperty("full_name") String fullName, @JsonProperty("private") boolean hidden, boolean archived) {
    }

    private record Repos(@JsonProperty("total_count") int total, List<Repo> repositories) {
    }

    private record Token(String token) {
    }

    private final RestClient http;

    public GithubAppClient(@Value("${casebase.github-app.api-url:https://api.github.com}") String url) {
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
            HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
        requests.setReadTimeout(TIMEOUT);
        this.http = RestClient.builder().baseUrl(url).requestFactory(requests)
            .defaultHeader("Accept", "application/vnd.github+json").build();
    }

    /** The code works once, and only this answer has the private key. */
    public NewApp convert(String code) {
        return call(() -> http.post().uri("/app-manifests/{code}/conversions", code).retrieve().body(NewApp.class));
    }

    public List<Installation> installations(long appId, String pem) {
        return call(() -> readInstallations(appId, pem));
    }

    private List<Installation> readInstallations(long appId, String pem) {
        List<Installation> all = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            Installation[] found = http.get().uri("/app/installations?per_page={size}&page={page}", PAGE, page)
                .header("Authorization", jwt(appId, pem)).retrieve().body(Installation[].class);
            all.addAll(List.of(found));
            if (found.length < PAGE) {
                break;
            }
        }
        return all;
    }

    public List<Repo> repositories(long appId, String pem, long installation) {
        return call(() -> readRepositories(appId, pem, installation));
    }

    private List<Repo> readRepositories(long appId, String pem, long installation) {
        String token = "Bearer " + token(appId, pem, installation, Map.of());
        List<Repo> all = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            Repos found = http.get().uri("/installation/repositories?per_page={size}&page={page}", PAGE, page)
                .header("Authorization", token).retrieve().body(Repos.class);
            all.addAll(found.repositories());
            if (found.repositories().size() < PAGE) {
                break;
            }
        }
        return all;
    }

    /** A token of one hour that only reads this repository. Empty when the app is not installed on it. */
    public Optional<String> readToken(long appId, String pem, String owner, String name) {
        try {
            Installation found = http.get().uri("/repos/{owner}/{name}/installation", owner, name)
                .header("Authorization", jwt(appId, pem)).retrieve().body(Installation.class);
            return Optional.of(token(appId, pem, found.id(),
                Map.of("repositories", List.of(name), "permissions", Map.of("contents", "read"))));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    private String token(long appId, String pem, long installation, Map<String, ?> limits) {
        return http.post().uri("/app/installations/{id}/access_tokens", installation).header("Authorization", jwt(appId, pem))
            .contentType(MediaType.APPLICATION_JSON).body(limits).retrieve().body(Token.class).token();
    }

    private static <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException e) {
            throw new GithubException(true, e);
        } catch (RestClientException e) {
            throw new GithubException(false, e);
        }
    }

    private static String jwt(long appId, String pem) {
        return "Bearer " + AppToken.create(appId, pem, Instant.now());
    }
}
