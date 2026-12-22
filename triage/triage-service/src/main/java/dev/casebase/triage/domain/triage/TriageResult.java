package dev.casebase.triage.domain.triage;

import java.math.BigDecimal;
import java.util.List;

import dev.casebase.triage.domain.triage.enums.Stack;

/** Degraded means the language model did not take part: only similar cases and files are available. */
public record TriageResult(Stack stack, List<SimilarCase> similarCases, List<SuspectFile> suspectFiles,
        String probableCause, BigDecimal confidence, boolean degraded, boolean cached, String model,
        String promptVersion, int inputTokens, int outputTokens, long latencyMs, BigDecimal costUsd) {
}
