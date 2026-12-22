package dev.casebase.triage.mcp;

import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.triage.domain.ticket.dtos.TicketRequestDto;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.triage.dtos.TicketContextDto;
import dev.casebase.triage.domain.triage.dtos.TriageResponseDto;
import dev.casebase.triage.domain.triage.service.TriagePipeline;
import dev.casebase.triage.domain.triage.service.TriageService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class TriageMcpTools {

    private static final int MAX_DESCRIPTION = 20_000;

    private final TriageService triages;
    private final TriagePipeline pipeline;

    public TriageMcpTools(TriageService triages, TriagePipeline pipeline) {
        this.triages = triages;
        this.pipeline = pipeline;
    }

    @McpTool(name = "get_ticket_context", description = """
        Collect the evidence for a support ticket in one call: likely stack, the best similar cases in full, other \
        related cases and the files most likely to be involved, each with its reason. Call this FIRST when the user \
        brings a ticket. It uses no language model and answers in a few seconds: you do the diagnosis. Cases are hints, \
        not proof, so open the suspect files and confirm the cause before changing code.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public TicketContextDto getTicketContext(
            @McpToolParam(description = "The whole ticket as the user wrote it, with error messages and steps. "
                + "Portuguese or English.") String description,
            @McpToolParam(description = "Limit files of the code map to one repository, as owner/name. "
                + "Leave out when unknown.", required = false) String repo) {
        return pipeline.evidence(ticket(description), repo == null || repo.isBlank() ? null : repo.strip());
    }

    @McpTool(name = "triage_ticket", description = """
        Ask the language model of the server for a second opinion on a ticket, and save it: likely stack, similar \
        cases, up to five suspect files and the probable cause with a confidence from 0 to 1. Call this only when the \
        user asks for the triage of the server; otherwise use get_ticket_context. It may take up to two minutes. Everything returned is a hypothesis: open the suspect files \
        and confirm before changing code. When degraded is true the language model was unavailable and only cases and \
        files are filled in.""",
        annotations = @McpAnnotations(destructiveHint = false, openWorldHint = false))
    public TriageResponseDto triageTicket(
            @McpToolParam(description = "The whole ticket as the user wrote it, with error messages and steps. "
                + "Portuguese or English.") String description,
            @McpToolParam(description = "Limit suspect files to one repository of the code map, as owner/name. "
                + "Leave out when unknown.", required = false) String repo) {
        return new TriageResponseDto(triages.triage(new TicketRequestDto(ticket(description), repo, null),
            TicketSource.MCP));
    }

    private static String ticket(String description) {
        if (description == null || description.isBlank() || description.length() > MAX_DESCRIPTION) {
            throw new BusinessRuleException("description is required and must have at most 20000 characters.");
        }
        return description;
    }
}
