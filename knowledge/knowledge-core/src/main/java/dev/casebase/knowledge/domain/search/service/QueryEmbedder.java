package dev.casebase.knowledge.domain.search.service;

import java.time.Duration;

import dev.casebase.commons.cache.TextCache;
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
    private static final String CACHE = "query-embedding";
    private static final Duration TTL = Duration.ofDays(7);

    private final EmbeddingClient embeddings;
    private final TextCache cache;

    public QueryEmbedder(EmbeddingClient embeddings, TextCache cache) {
        this.embeddings = embeddings;
        this.cache = cache;
    }

    /** Hybrid search falls back to full-text when the model is down; pure vector search reports the error. */
    public QueryVector embed(String query, SearchMode mode) {
        if (!mode.usesVector() || !embeddings.enabled()) {
            return QueryVector.NONE;
        }
        try {
            String text = query.length() > MAX_CHARS ? query.substring(0, MAX_CHARS) : query;
            String vector = cache.get(CACHE, embeddings.model() + '\n' + text, TTL,
                () -> ChunkRepository.literal(embeddings.embed(text)));
            return new QueryVector(vector, embeddings.model());
        } catch (RuntimeException e) {
            if (mode == SearchMode.VECTOR) {
                throw e;
            }
            log.warn("Embedding model unavailable, using full-text search only: {}", e.getMessage());
            return QueryVector.NONE;
        }
    }
}
