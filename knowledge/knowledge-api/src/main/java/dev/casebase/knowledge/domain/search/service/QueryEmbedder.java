package dev.casebase.knowledge.domain.search.service;

import dev.casebase.knowledge.domain.chunk.repository.ChunkRepository;
import dev.casebase.knowledge.domain.search.QueryVector;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.infra.embedding.EmbeddingClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class QueryEmbedder {

    private static final Logger log = LoggerFactory.getLogger(QueryEmbedder.class);
    private static final int MAX_CHARS = 4000;

    private final EmbeddingClient embeddings;

    public QueryEmbedder(EmbeddingClient embeddings) {
        this.embeddings = embeddings;
    }

    /** Hybrid search falls back to full-text when the model is down; pure vector search reports the error. */
    public QueryVector embed(String query, SearchMode mode) {
        if (!mode.usesVector() || !embeddings.enabled()) {
            return QueryVector.NONE;
        }
        try {
            float[] vector = embeddings.embed(query.length() > MAX_CHARS ? query.substring(0, MAX_CHARS) : query);
            return new QueryVector(ChunkRepository.literal(vector), embeddings.model());
        } catch (RuntimeException e) {
            if (mode == SearchMode.VECTOR) {
                throw e;
            }
            log.warn("Embedding model unavailable, using full-text search only: {}", e.getMessage());
            return QueryVector.NONE;
        }
    }
}
