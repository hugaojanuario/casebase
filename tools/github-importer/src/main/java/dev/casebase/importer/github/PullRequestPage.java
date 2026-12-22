package dev.casebase.importer.github;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PullRequestPage(Data data, List<GraphQlError> errors) {

    public record GraphQlError(String type, String message) {
    }

    public record Data(Repository repository, RateLimit rateLimit) {
    }

    public record RateLimit(int remaining, Instant resetAt) {
    }

    public record Repository(PullRequests pullRequests) {
    }

    public record PullRequests(PageInfo pageInfo, List<PullRequest> nodes) {
    }

    public record PageInfo(boolean hasNextPage, String endCursor) {
    }

    public record PullRequest(int number, String title, String body, Instant mergedAt, int changedFiles, Files files,
            Issues closingIssuesReferences) {
    }

    public record Files(List<File> nodes) {
    }

    public record File(String path) {
    }

    public record Issues(List<Issue> nodes) {
    }

    public record Issue(int number, String title, String body, Instant createdAt, IssueRepository repository,
            Labels labels) {
    }

    public record IssueRepository(String nameWithOwner) {
    }

    public record Labels(List<Label> nodes) {
    }

    public record Label(String name) {
    }
}
