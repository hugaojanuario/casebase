package dev.casebase.triage.domain.ticket.controller;

import java.io.IOException;
import java.io.InputStream;

import dev.casebase.triage.domain.ticket.Ticket;
import dev.casebase.triage.domain.ticket.dtos.GithubIssueEventDto;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.ticket.service.TicketService;
import dev.casebase.triage.infra.github.GithubProperties;
import dev.casebase.triage.infra.github.WebhookSignature;
import dev.casebase.triage.messaging.TicketPublisher;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/** Authenticated by the signature of the body instead of the API key, which GitHub cannot send. */
@RestController
@Tag(name = "Tickets")
public class GithubWebhookController {

    /** Anyone may send a body here, and it is read before its signature is known. GitHub limits an issue to 64 KB of text. */
    private static final int MAX_BODY = 1024 * 1024;

    private final WebhookSignature signature;
    private final GithubProperties github;
    private final TicketService tickets;
    private final TicketPublisher publisher;
    private final JsonMapper json;

    public GithubWebhookController(WebhookSignature signature, GithubProperties github, TicketService tickets,
            TicketPublisher publisher, JsonMapper json) {
        this.signature = signature;
        this.github = github;
        this.tickets = tickets;
        this.publisher = publisher;
        this.json = json.rebuild().propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build();
    }

    @PostMapping("/webhooks/github")
    @Operation(summary = "Receive opened issues from GitHub and queue their triage")
    ResponseEntity<Void> receive(InputStream content,
            @RequestHeader(name = "X-Hub-Signature-256", required = false) String hash,
            @RequestHeader(name = "X-GitHub-Event", defaultValue = "") String type) throws IOException {
        byte[] body = content.readNBytes(MAX_BODY + 1);
        if (body.length > MAX_BODY) {
            return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).build();
        }
        if (!signature.matches(body, hash)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!type.equals("issues")) {
            return ResponseEntity.noContent().build();
        }
        GithubIssueEventDto event = json.readValue(body, GithubIssueEventDto.class);
        if (!"opened".equals(event.action()) || !github.accepts(event.repository().fullName())) {
            return ResponseEntity.noContent().build();
        }
        Ticket ticket = tickets.save(event.toTicket(), TicketSource.GITHUB);
        publisher.opened(ticket.getId());
        return ResponseEntity.accepted().build();
    }
}
