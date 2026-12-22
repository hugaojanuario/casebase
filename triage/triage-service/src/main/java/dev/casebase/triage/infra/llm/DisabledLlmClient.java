package dev.casebase.triage.infra.llm;

public class DisabledLlmClient implements LlmClient {

    @Override
    public boolean enabled() {
        return false;
    }

    @Override
    public String model() {
        return null;
    }

    @Override
    public <T> LlmAnswer<T> ask(String prompt, Class<T> type) {
        throw new IllegalStateException("The language model is disabled (spring.ai.model.chat=none).");
    }
}
