package dev.casebase.triage.infra.llm;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.EntityParamSpec;
import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;

public class SpringAiLlmClient implements LlmClient {

    private final ChatClient chat;
    private final String model;

    public SpringAiLlmClient(ChatModel chatModel, String model) {
        this.chat = ChatClient.create(chatModel);
        this.model = model;
    }

    @Override
    public boolean enabled() {
        return true;
    }

    @Override
    public String model() {
        return model;
    }

    @Override
    @Retry(name = "llm")
    @CircuitBreaker(name = "llm")
    public <T> LlmAnswer<T> ask(String prompt, Class<T> type) {
        ResponseEntity<ChatResponse, T> response = chat.prompt().user(u -> u.text("{prompt}").param("prompt", prompt))
            .call().responseEntity(type, EntityParamSpec::useProviderStructuredOutput);
        if (response.entity() == null) {
            throw new IllegalStateException("The model returned no content");
        }
        Usage usage = response.response().getMetadata().getUsage();
        return new LlmAnswer<>(response.entity(), usage.getPromptTokens(), usage.getCompletionTokens(), false);
    }
}
