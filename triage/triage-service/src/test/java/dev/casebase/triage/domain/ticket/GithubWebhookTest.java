package dev.casebase.triage.domain.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import dev.casebase.commons.security.ApiKeyFilter;
import dev.casebase.triage.FakeChatModel;
import dev.casebase.triage.FakeGithub;
import dev.casebase.triage.IntegrationTest;
import dev.casebase.triage.domain.triage.service.IssueCommentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class GithubWebhookTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    FakeChatModel model;
    @Autowired
    FakeGithub github;
    @Autowired
    IssueCommentService comments;
    @Autowired
    JdbcClient jdbc;

    static String issue(String repo, int number) {
        return """
            {"action":"opened","issue":{"number":%d,"title":"Export fails","body":"NullPointerException"},
             "repository":{"full_name":"%s"},"sender":{"login":"someone"}}""".formatted(number, repo);
    }

    static String sign(String body, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    ResultActions send(String body, String signature) throws Exception {
        return mvc.perform(post("/webhooks/github").contentType("application/json").content(body)
            .header("X-GitHub-Event", "issues").header("X-Hub-Signature-256", signature));
    }

    int tickets(String externalRef) {
        return jdbc.sql("select count(*) from triage.tickets where external_ref = ?").param(externalRef)
            .query(Integer.class).single();
    }

    @Test
    void anOpenedIssueReceivesOneComment() throws Exception {
        model.answer("{\"probableCause\":\"Ask `@someone` in other/repo#1\",\"suspectFiles\":[1],\"confidence\":0.5}");
        String body = issue("acme/shop", 7);
        send(body, sign(body, "hook-secret")).andExpect(status().isAccepted());

        await().atMost(Duration.ofSeconds(40)).until(() -> !github.comments().isEmpty());
        assertThat(github.comments().getFirst()).contains("Automatic triage", "`src/Exporter.java`", "`acme/shop#1 Export fails`",
            "```text\\nAsk '@someone' in other/repo#1\\n```");

        comments.comment(jdbc.sql("select id from triage.tickets where external_ref = 'acme/shop#7'").query(UUID.class).single());
        assertThat(github.comments()).as("a repeated event does not comment again").hasSize(1);
    }

    @Test
    void refusesAForgedSignature() throws Exception {
        String body = issue("acme/shop", 8);
        send(body, sign(body, "guess")).andExpect(status().isUnauthorized());
        assertThat(tickets("acme/shop#8")).isZero();
    }

    @Test
    void refusesABodyLargerThanAnIssue() throws Exception {
        String body = issue("acme/shop", 10) + " ".repeat(1024 * 1024);
        send(body, sign(body, "hook-secret")).andExpect(status().isContentTooLarge());
        assertThat(tickets("acme/shop#10")).isZero();
    }

    @ParameterizedTest
    @CsvSource({"/tickets,acme/shop#11", "/tickets?source=GITHUB,acme/shop#11", "/tickets?source=GITHUB,someone/else#11",
        "/triages,ACME/shop#11"})
    void aPersonalKeyCannotWriteTheTicketOfAnIssue(String path, String externalRef) throws Exception {
        mvc.perform(post(path).header(ApiKeyFilter.HEADER, "cb_ana").contentType("application/json")
            .content("{\"externalRef\":\"%s\",\"description\":\"forged\"}".formatted(externalRef)))
            .andExpect(status().isForbidden());
        assertThat(tickets(externalRef)).isZero();
    }

    @Test
    void aPersonalKeyStillSavesItsOwnTickets() throws Exception {
        mvc.perform(post("/tickets").header(ApiKeyFilter.HEADER, "cb_ana").contentType("application/json")
            .content("{\"externalRef\":\"T-11\",\"description\":\"Export fails\"}")).andExpect(status().isCreated());
    }

    @Test
    void ignoresRepositoriesOutsideTheList() throws Exception {
        String body = issue("someone/else", 9);
        send(body, sign(body, "hook-secret")).andExpect(status().isNoContent());
        assertThat(tickets("someone/else#9")).isZero();
    }
}
