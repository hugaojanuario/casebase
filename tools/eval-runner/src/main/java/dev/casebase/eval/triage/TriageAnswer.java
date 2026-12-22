package dev.casebase.eval.triage;

import java.util.List;

public record TriageAnswer(String externalRef, String stack, String probableCause, List<SuspectFile> suspectFiles,
        boolean degraded, boolean cached, String model, String promptVersion, int inputTokens, int outputTokens,
        long latencyMs, double costUsd) {

    public record SuspectFile(String path) {
    }

    TriageAnswer of(String ref) {
        return new TriageAnswer(ref, stack, probableCause, suspectFiles, degraded, cached, model, promptVersion,
            inputTokens, outputTokens, latencyMs, costUsd);
    }

    public List<String> files() {
        return suspectFiles.stream().map(SuspectFile::path).toList();
    }
}
