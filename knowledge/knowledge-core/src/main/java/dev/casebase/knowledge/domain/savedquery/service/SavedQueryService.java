package dev.casebase.knowledge.domain.savedquery.service;

import java.util.List;

import dev.casebase.knowledge.domain.savedquery.SavedQuery;
import dev.casebase.knowledge.domain.savedquery.dtos.SavedQueryRequestDto;
import dev.casebase.knowledge.domain.savedquery.repository.SavedQueryRepository;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.knowledge.infra.redaction.Redactor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SavedQueryService {

    private final SavedQueryRepository queries;
    private final Redactor redactor;

    public SavedQueryService(SavedQueryRepository queries, Redactor redactor) {
        this.queries = queries;
        this.redactor = redactor;
    }

    @Transactional(readOnly = true)
    public Page<SavedQuery> list(Pageable pageable) {
        return queries.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<SavedQuery> search(String query, DatabaseKind dialect, int limit) {
        return queries.search(query, dialect == null ? null : dialect.name(), limit);
    }

    @Transactional
    public SavedQuery save(SavedQueryRequestDto dto) {
        return queries.save(new SavedQuery(redactor.redact(dto.title()), dto.dialect(), redactor.redact(dto.sql()),
            redactor.redact(dto.description()), redactor.redact(dto.tags())));
    }
}
