package dev.casebase.knowledge.domain.search.service;

import java.util.List;

import dev.casebase.knowledge.domain.search.ExactTerms;
import dev.casebase.knowledge.domain.search.QueryVector;
import dev.casebase.knowledge.domain.search.dtos.CaseSearchResultDto;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.repository.CaseSearchRepository;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class CaseSearchService {

    private final CaseSearchRepository search;
    private final QueryEmbedder embedder;
    private final TransactionOperations transaction;

    public CaseSearchService(CaseSearchRepository search, QueryEmbedder embedder, TransactionOperations transaction) {
        this.search = search;
        this.embedder = embedder;
        this.transaction = transaction;
    }

    public List<CaseSearchResultDto> search(String query, Stack stack, SearchMode mode, int limit) {
        QueryVector vector = embedder.embed(query, mode);
        String text = mode == SearchMode.HYBRID && vector.literal() != null ? ExactTerms.of(query) : query;
        return transaction.execute(tx -> search.search(query, text, vector, stack, mode, limit));
    }
}
