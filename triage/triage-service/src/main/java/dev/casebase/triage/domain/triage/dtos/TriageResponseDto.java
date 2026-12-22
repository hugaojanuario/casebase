package dev.casebase.triage.domain.triage.dtos;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import dev.casebase.triage.domain.triage.SimilarCase;
import dev.casebase.triage.domain.triage.SuspectFile;
import dev.casebase.triage.domain.triage.Triage;
import dev.casebase.triage.domain.triage.enums.Stack;

public record TriageResponseDto(UUID id, UUID ticketId, Stack stack, String probableCause, BigDecimal confidence,
        List<SuspectFile> suspectFiles, List<SimilarCase> similarCases, boolean degraded, boolean cached, String model,
        String promptVersion, int inputTokens, int outputTokens, long latencyMs, BigDecimal costUsd,
        OffsetDateTime createdAt) {

    public TriageResponseDto(Triage t) {
        this(t.getId(), t.getTicket().getId(), t.getPredictedStack(), t.getProbableCause(), t.getConfidence(),
            t.getSuspectFiles(), t.getSimilarCases(), t.isDegraded(), t.isCached(), t.getModel(), t.getPromptVersion(),
            t.getInputTokens(), t.getOutputTokens(), t.getLatencyMs(), t.getCostUsd(), t.getCreatedAt());
    }
}
