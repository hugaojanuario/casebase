package dev.casebase.triage.config;

import dev.casebase.commons.cache.TextCache;
import dev.casebase.triage.infra.llm.CachedLlmClient;
import dev.casebase.triage.infra.llm.DisabledLlmClient;
import dev.casebase.triage.infra.llm.LlmClient;
import dev.casebase.triage.infra.llm.LlmProperties;
import dev.casebase.triage.infra.llm.SpringAiLlmClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class LlmConfig {

    /** A bean of its own so the Resilience4j annotations apply. */
    @Bean
    LlmClient modelLlmClient(ObjectProvider<ChatModel> chatModel, LlmProperties properties) {
        ChatModel available = chatModel.getIfAvailable();
        return available == null ? new DisabledLlmClient() : new SpringAiLlmClient(available, properties.model());
    }

    @Bean
    @Primary
    LlmClient llmClient(LlmClient modelLlmClient, TextCache cache, JsonMapper json, LlmProperties properties) {
        return new CachedLlmClient(modelLlmClient, cache, json, properties.cacheTtl());
    }
}
