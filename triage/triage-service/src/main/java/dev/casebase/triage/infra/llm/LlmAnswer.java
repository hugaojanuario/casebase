package dev.casebase.triage.infra.llm;

/** A cached answer used no tokens. */
public record LlmAnswer<T>(T content, int inputTokens, int outputTokens, boolean cached) {
}
