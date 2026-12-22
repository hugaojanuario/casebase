package dev.casebase.triage.domain.status.dtos;

import java.util.List;

/** A null model means that only assistants connected through MCP make the diagnosis. */
public record TriageStatusDto(String chatModel, List<String> webhookRepos) {
}
