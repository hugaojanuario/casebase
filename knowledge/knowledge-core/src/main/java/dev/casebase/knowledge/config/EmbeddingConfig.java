package dev.casebase.knowledge.config;

import dev.casebase.knowledge.infra.embedding.DisabledEmbeddingClient;
import dev.casebase.knowledge.infra.embedding.EmbeddingClient;
import dev.casebase.knowledge.infra.embedding.SpringAiEmbeddingClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EmbeddingConfig {

    @Bean
    EmbeddingClient embeddingClient(ObjectProvider<EmbeddingModel> embeddingModel,
            @Value("${casebase.embedding.model}") String model) {
        EmbeddingModel available = embeddingModel.getIfAvailable();
        return available == null ? new DisabledEmbeddingClient() : new SpringAiEmbeddingClient(available, model);
    }
}
