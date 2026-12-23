package dev.casebase.knowledge.mcp;

import java.util.UUID;

import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.service.SupportCaseService;
import org.springframework.ai.mcp.annotation.McpArg;
import org.springframework.ai.mcp.annotation.McpPrompt;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;

/** What the user picks by hand in the client: a ready-made request and a case to attach to the conversation. */
@Component
public class KnowledgeMcpPrompts {

    private final SupportCaseService cases;

    public KnowledgeMcpPrompts(SupportCaseService cases) {
        this.cases = cases;
    }

    @McpPrompt(name = "solve_ticket", title = "Solve a ticket",
        description = "Investigate a support ticket starting from the cases already solved")
    public String solveTicket(@McpArg(name = "ticket", description = "The ticket, as the user wrote it",
            required = true) String ticket) {
        return """
            Investigate the support ticket below.
            1. Call get_ticket_context when it is available. If it is not, call search_similar_cases with the symptom \
            and read the promising ones with get_case.
            2. When you do not know where the code lives, call search_code. The file \
            ~/.config/casebase/repos.tsv on this computer, when it exists, has the local clone of each repository.
            3. Look for the same cause in the code before proposing anything. A similar case is a hint, not proof.
            4. Show the root cause with evidence, then the smallest fix.
            5. When I agree, apply it in the local clone, in a new branch, without touching uncommitted work. If the \
            repository is not on this computer, ask me before cloning it. Commit or push only when I ask.
            6. When I confirm that it is solved, offer to save it with register_case.

            Ticket:
            %s""".formatted(ticket);
    }

    @McpResource(name = "case", uri = "case://{id}", mimeType = "text/markdown",
        description = "A solved case, by the id returned by search_similar_cases")
    public String solvedCase(String id) {
        SupportCase c = find(id);
        StringBuilder text = new StringBuilder("# ").append(c.getTitle()).append('\n');
        section(text, "Symptom", c.getSymptom());
        section(text, "Root cause", c.getRootCause());
        section(text, "Solution", c.getSolution());
        section(text, "Changed files", String.join("\n", c.getFilesChanged()));
        section(text, "Lessons", c.getLessons());
        return text.toString();
    }

    private SupportCase find(String id) {
        try {
            return cases.get(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("The case id must be a UUID.");
        }
    }

    private static void section(StringBuilder text, String title, String content) {
        if (content != null && !content.isBlank()) {
            text.append("\n## ").append(title).append('\n').append(content).append('\n');
        }
    }
}
