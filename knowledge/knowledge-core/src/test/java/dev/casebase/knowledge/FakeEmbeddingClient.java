package dev.casebase.knowledge;

import java.util.List;
import java.util.Locale;

import dev.casebase.knowledge.infra.embedding.EmbeddingClient;

/** Same words, near vectors. Known synonyms share a dimension, to prove what only the vector side can find. */
public class FakeEmbeddingClient implements EmbeddingClient {

    private volatile boolean down;

    public void down(boolean down) {
        this.down = down;
    }

    public boolean isDown() {
        return down;
    }

    @Override
    public boolean enabled() {
        return true;
    }

    @Override
    public String model() {
        return "fake";
    }

    @Override
    public List<float[]> embed(List<String> texts) {
        if (down) {
            throw new IllegalStateException("model down");
        }
        return texts.stream().map(FakeEmbeddingClient::vector).toList();
    }

    private static float[] vector(String text) {
        float[] v = new float[1024];
        v[0] = 0.01f;
        for (String word : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            v[Math.floorMod((word.equals("automobile") ? "car" : word).hashCode(), 1023) + 1] += 1;
        }
        return v;
    }
}
