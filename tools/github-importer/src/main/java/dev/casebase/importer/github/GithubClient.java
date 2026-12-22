package dev.casebase.importer.github;

import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.casebase.importer.ImporterProperties;
import dev.casebase.importer.github.PullRequestPage.RateLimit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class GithubClient {

    private static final Logger log = LoggerFactory.getLogger(GithubClient.class);
    private static final int MIN_REMAINING = 20;
    private static final int MAX_ATTEMPTS = 5;

    private static final String MERGED_PULL_REQUESTS = """
        query($owner: String!, $name: String!, $cursor: String) {
          rateLimit { remaining resetAt }
          repository(owner: $owner, name: $name) {
            pullRequests(states: MERGED, first: 50, after: $cursor, orderBy: {field: CREATED_AT, direction: DESC}) {
              pageInfo { hasNextPage endCursor }
              nodes {
                number title body mergedAt changedFiles
                files(first: 50) { nodes { path } }
                closingIssuesReferences(first: 3) {
                  nodes { number title body createdAt repository { nameWithOwner } labels(first: 10) { nodes { name } } }
                }
              }
            }
          }
        }
        """;

    private final RestClient http;

    public GithubClient(RestClient.Builder builder, ImporterProperties properties) {
        if (!properties.githubToken().isBlank()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.githubToken());
        }
        this.http = builder.baseUrl(properties.githubUrl()).build();
    }

    public PullRequestPage mergedPullRequests(String repo, String cursor) {
        String[] parts = repo.split("/", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Repository must be owner/name: " + repo);
        }
        Map<String, Object> variables = new HashMap<>(Map.of("owner", parts[0], "name", parts[1]));
        variables.put("cursor", cursor);
        PullRequestPage page = withRetry(() -> http.post().uri("/graphql").contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("query", MERGED_PULL_REQUESTS, "variables", variables)).retrieve().body(PullRequestPage.class));
        if (page.errors() != null && !page.errors().isEmpty()) {
            throw new IllegalStateException("GitHub: " + page.errors().getFirst().message());
        }
        waitForQuota(page.data().rateLimit());
        return page;
    }

    public <T> T readTarball(String repo, TarballReader<T> reader) {
        return http.get().uri("/repos/" + repo + "/tarball").exchange((request, response) -> {
            if (response.getStatusCode().isError()) {
                throw new IllegalStateException("GitHub returned " + response.getStatusCode() + " for " + repo);
            }
            return reader.read(response.getBody());
        });
    }

    public interface TarballReader<T> {
        T read(InputStream body) throws java.io.IOException;
    }

    private interface Call<T> {
        T run();
    }

    private static <T> T withRetry(Call<T> call) {
        for (int attempt = 1; ; attempt++) {
            Duration wait = Duration.ofSeconds(1L << attempt);
            try {
                T result = call.run();
                if (result != null) {
                    return result;
                }
                if (attempt == MAX_ATTEMPTS) {
                    throw new IllegalStateException("GitHub keeps returning an empty response.");
                }
            } catch (RestClientResponseException e) {
                HttpStatusCode status = e.getStatusCode();
                boolean limited = status.value() == 403 || status.value() == 429;
                String retryAfter = e.getResponseHeaders() == null ? null
                    : e.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER);
                if (attempt == MAX_ATTEMPTS || !(status.is5xxServerError() || limited && retryAfter != null)) {
                    throw e;
                }
                wait = retryAfter == null ? wait : Duration.ofSeconds(Long.parseLong(retryAfter));
            } catch (ResourceAccessException e) {
                if (attempt == MAX_ATTEMPTS) {
                    throw e;
                }
            }
            log.warn("GitHub call failed, waiting {}s", wait.toSeconds());
            sleep(wait);
        }
    }

    private static void waitForQuota(RateLimit limit) {
        if (limit != null && limit.remaining() < MIN_REMAINING) {
            Duration wait = Duration.between(Instant.now(), limit.resetAt()).plusSeconds(5);
            log.warn("GitHub quota almost used up, waiting {}s", wait.toSeconds());
            sleep(wait);
        }
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration.isNegative() ? Duration.ZERO : duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    static List<String> paths(PullRequestPage.PullRequest pr) {
        return pr.files() == null ? List.of() : pr.files().nodes().stream().map(PullRequestPage.File::path).toList();
    }
}
