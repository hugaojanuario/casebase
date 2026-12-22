package dev.casebase.triage.mcp;

import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.triage.domain.ticket.dtos.TicketRequestDto;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.triage.dtos.TriageResponseDto;
import dev.casebase.triage.domain.triage.service.TriageService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class TriageMcpTools {

    private static final int MAX_DESCRIPTION = 20_000;

    private final TriageService triages;

    public TriageMcpTools(TriageService triages) {
        this.triages = triages;
    }

    @McpTool(name = "triage_ticket", description = """
        Make the first analysis of a new support ticket: likely stack, similar solved cases, up to five suspect files \
        and the probable cause with a confidence from 0 to 1. Call this once, when the user brings a ticket that was \
        not analyzed yet. It may take up to two minutes. Everything returned is a hypothesis: open the suspect files \
        and confirm before changing code. When degraded is true the language model was unavailable and only cases and \
        files are filled in.""",
        annotations = @McpAnnotations(destructiveHint = false, openWorldHint = false))
    public TriageResponseDto triageTicket(
            @McpToolParam(description = "The whole ticket as the user wrote it, with error messages and steps. "
                + "Portuguese or English.") String description,
            @McpToolParam(description = "Limit suspect files to one repository of the code map, as owner/name. "
                + "Leave out when unknown.", required = false) String repo) {
        if (description == null || description.isBlank() || description.length() > MAX_DESCRIPTION) {
            throw new BusinessRuleException("description is required and must have at most 20000 characters.");
        }
        return new TriageResponseDto(triages.triage(new TicketRequestDto(description, repo, null), TicketSource.MCP));
    }
}
