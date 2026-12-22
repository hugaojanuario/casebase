package dev.casebase.knowledge.infra.embedding;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.embedding.EmbeddingModel;

public class SpringAiEmbeddingClient implements EmbeddingClient {

    /** Small, because without a GPU each text may take seconds and the whole batch shares one timeout. */
    private static final int BATCH = 8;

    private final EmbeddingModel embeddingModel;
    private final String model;

    public SpringAiEmbeddingClient(EmbeddingModel embeddingModel, String model) {
        this.embeddingModel = embeddingModel;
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
    public List<float[]> embed(List<String> texts) {
        List<float[]> vectors = new ArrayList<>(texts.size());
        for (int i = 0; i < texts.size(); i += BATCH) {
            vectors.addAll(embeddingModel.embed(texts.subList(i, Math.min(i + BATCH, texts.size()))));
        }
        return vectors;
    }
}
