package dev.casebase.importer.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import dev.casebase.importer.ImporterProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GithubClientTest {

    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    final GithubClient client = new GithubClient(builder, new ImporterProperties("https://github.test", "token", "", "", ""));

    @Test
    void waitsAndRetriesWhenGithubAsksTo() {
        server.expect(requestTo("https://github.test/graphql"))
            .andRespond(withStatus(HttpStatus.FORBIDDEN).header("Retry-After", "0"));
        server.expect(requestTo("https://github.test/graphql")).andRespond(withSuccess());
        server.expect(requestTo("https://github.test/graphql")).andExpect(header("Authorization", "Bearer token"))
            .andExpect(jsonPath("$.variables.owner").value("acme"))
            .andRespond(withSuccess("""
                {"data":{"rateLimit":{"remaining":4000,"resetAt":"2026-01-01T00:00:00Z"},
                 "repository":{"pullRequests":{"pageInfo":{"hasNextPage":false,"endCursor":"c"},"nodes":[]}}}}
                """, MediaType.APPLICATION_JSON));

        PullRequestPage page = client.mergedPullRequests("acme/shop", null);
        assertThat(page.data().repository().pullRequests().pageInfo().endCursor()).isEqualTo("c");
        server.verify();
    }

    @Test
    void reportsGraphqlErrors() {
        server.expect(requestTo("https://github.test/graphql")).andRespond(withSuccess(
            "{\"data\":{\"repository\":null},\"errors\":[{\"type\":\"NOT_FOUND\",\"message\":\"No such repo\"}]}",
            MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.mergedPullRequests("acme/nope", null)).hasMessageContaining("No such repo");
    }
}
