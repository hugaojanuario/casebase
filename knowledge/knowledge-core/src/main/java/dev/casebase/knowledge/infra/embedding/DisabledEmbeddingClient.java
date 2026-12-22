package dev.casebase.knowledge.infra.embedding;

import java.util.List;

public class DisabledEmbeddingClient implements EmbeddingClient {

    @Override
    public boolean enabled() {
        return false;
    }

    @Override
    public String model() {
        return null;
    }

    @Override
    public List<float[]> embed(List<String> texts) {
        throw new IllegalStateException("Embeddings are disabled (spring.ai.model.embedding=none).");
    }
}
