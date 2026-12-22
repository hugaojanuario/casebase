package dev.casebase.knowledge.domain.search.service;

import java.util.List;

import dev.casebase.knowledge.domain.document.dtos.DocumentSearchResultDto;
import dev.casebase.knowledge.domain.search.ExactTerms;
import dev.casebase.knowledge.domain.search.QueryVector;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.repository.DocumentSearchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class DocumentSearchService {

    private final DocumentSearchRepository search;
    private final QueryEmbedder embedder;
    private final TransactionOperations transaction;

    public DocumentSearchService(DocumentSearchRepository search, QueryEmbedder embedder,
            TransactionOperations transaction) {
        this.search = search;
        this.embedder = embedder;
        this.transaction = transaction;
    }

    public List<DocumentSearchResultDto> search(String query, SearchMode mode, int limit) {
        QueryVector vector = embedder.embed(query, mode);
        String text = mode == SearchMode.HYBRID && vector.literal() != null ? ExactTerms.of(query) : query;
        return transaction.execute(tx -> search.search(text, vector, mode, limit));
    }
}
