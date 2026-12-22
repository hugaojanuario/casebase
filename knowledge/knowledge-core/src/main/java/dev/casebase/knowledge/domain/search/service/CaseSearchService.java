package dev.casebase.knowledge.domain.search.service;

import java.time.Duration;
import java.util.List;

import dev.casebase.knowledge.domain.search.ExactTerms;
import dev.casebase.knowledge.domain.search.QueryVector;
import dev.casebase.knowledge.domain.search.dtos.CaseSearchResultDto;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.repository.CaseSearchRepository;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class CaseSearchService {

    /** Target of the search SLO. */
    private static final Duration TARGET = Duration.ofMillis(300);

    private final CaseSearchRepository search;
    private final QueryEmbedder embedder;
    private final TransactionOperations transaction;
    private final MeterRegistry meters;

    public CaseSearchService(CaseSearchRepository search, QueryEmbedder embedder, TransactionOperations transaction,
            MeterRegistry meters) {
        this.search = search;
        this.embedder = embedder;
        this.transaction = transaction;
        this.meters = meters;
    }

    public List<CaseSearchResultDto> search(String query, Stack stack, SearchMode mode, int limit) {
        long start = System.nanoTime();
        QueryVector vector = embedder.embed(query, mode);
        String text = mode == SearchMode.HYBRID && vector.literal() != null ? ExactTerms.of(query) : query;
        List<CaseSearchResultDto> results = transaction
            .execute(tx -> search.search(query, text, vector, stack, mode, limit));
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);
        meters.timer("casebase.search", "mode", mode.name(), "in_target", String.valueOf(elapsed.compareTo(TARGET) <= 0))
            .record(elapsed);
        return results;
    }
}
