package dev.casebase.knowledge.domain.search.service;

import java.util.List;

import dev.casebase.knowledge.domain.search.dtos.CaseSearchResultDto;
import dev.casebase.knowledge.domain.search.repository.CaseSearchRepository;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CaseSearchService {

    private final CaseSearchRepository search;

    public CaseSearchService(CaseSearchRepository search) {
        this.search = search;
    }

    @Transactional(readOnly = true)
    public List<CaseSearchResultDto> search(String query, Stack stack, int limit) {
        return search.fullText(query, stack, limit);
    }
}
