package dev.casebase.knowledge.domain.search.service;

import java.util.List;

import dev.casebase.knowledge.domain.codefile.dtos.CodeSearchResultDto;
import dev.casebase.knowledge.domain.search.QueryVector;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.repository.CodeSearchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class CodeSearchService {

    private final CodeSearchRepository search;
    private final QueryEmbedder embedder;
    private final TransactionOperations transaction;

    public CodeSearchService(CodeSearchRepository search, QueryEmbedder embedder, TransactionOperations transaction) {
        this.search = search;
        this.embedder = embedder;
        this.transaction = transaction;
    }

    public List<CodeSearchResultDto> search(String query, String repo, SearchMode mode, int limit) {
        QueryVector vector = embedder.embed(query, mode);
        return transaction.execute(tx -> search.search(query, vector, repo, mode, limit));
    }
}
