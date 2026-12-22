package dev.casebase.knowledge.infra.embedding;

import java.util.List;

/** The only door to embedding models. Vectors of different models are never compared with each other. */
public interface EmbeddingClient {

    boolean enabled();

    String model();

    List<float[]> embed(List<String> texts);

    default float[] embed(String text) {
        return embed(List.of(text)).getFirst();
    }
}
