package dev.casebase.triage.infra.llm;

/** The only door to language models. */
public interface LlmClient {

    boolean enabled();

    String model();

    <T> LlmAnswer<T> ask(String prompt, Class<T> type);
}
