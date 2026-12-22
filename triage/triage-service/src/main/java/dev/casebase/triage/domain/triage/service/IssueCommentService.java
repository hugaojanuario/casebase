package dev.casebase.triage.domain.triage.service;

import java.util.UUID;
import java.util.stream.Collectors;

import dev.casebase.triage.domain.ticket.Ticket;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.ticket.service.TicketService;
import dev.casebase.triage.domain.triage.Triage;
import dev.casebase.triage.infra.github.GithubClient;
import dev.casebase.triage.infra.github.GithubProperties;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/** Answers issues that came from an accepted repository. The marker makes a repeated event harmless. */
@Service
public class IssueCommentService {

    static final String MARKER = "<!-- casebase-triage -->";

    private final TicketService tickets;
    private final TriageService triages;
    private final GithubClient github;
    private final GithubProperties properties;

    public IssueCommentService(TicketService tickets, TriageService triages, GithubClient github,
            GithubProperties properties) {
        this.tickets = tickets;
        this.triages = triages;
        this.github = github;
        this.properties = properties;
    }

    public void comment(UUID ticketId) {
        if (!properties.canComment()) {
            return;
        }
        Ticket ticket = tickets.get(ticketId);
        String[] ref = String.valueOf(ticket.getExternalRef()).split("#", 2);
        if (ticket.getSource() != TicketSource.GITHUB || ref.length != 2 || !properties.accepts(ref[0])
                || github.hasComment(ref[0], ref[1], MARKER)) {
            return;
        }
        triages.list(ticketId, PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "createdAt"))).stream().findFirst()
            .ifPresent(t -> github.comment(ref[0], ref[1], text(t)));
    }

    /** Everything goes as code: text from an issue or a model must not mention people or link other projects. */
    static String text(Triage t) {
        StringBuilder text = new StringBuilder(MARKER)
            .append("\n### Automatic triage\nA first guess to verify, not a diagnosis.\n");
        if (t.getPredictedStack() != null) {
            text.append("\n**Stack:** ").append(code(t.getPredictedStack().name())).append('\n');
        }
        if (t.getProbableCause() != null) {
            text.append("\n**Probable cause**\n```text\n").append(t.getProbableCause().replace("`", "'")).append("\n```\n");
        }
        if (!t.getSuspectFiles().isEmpty()) {
            text.append("\n**Files to check**\n").append(t.getSuspectFiles().stream()
                .map(f -> "- " + code(f.path())).collect(Collectors.joining("\n"))).append('\n');
        }
        if (!t.getSimilarCases().isEmpty()) {
            text.append("\n**Similar solved cases**\n").append(t.getSimilarCases().stream()
                .map(c -> "- " + code((c.externalRef() == null ? "" : c.externalRef() + " ") + c.title()))
                .collect(Collectors.joining("\n"))).append('\n');
        }
        return text.toString();
    }

    private static String code(String value) {
        return "`" + value.replace("`", "'").replaceAll("\\s+", " ") + "`";
    }
}
