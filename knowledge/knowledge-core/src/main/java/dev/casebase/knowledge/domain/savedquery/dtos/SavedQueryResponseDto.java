package dev.casebase.knowledge.domain.savedquery.dtos;

import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.savedquery.SavedQuery;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;

public record SavedQueryResponseDto(UUID id, String title, DatabaseKind dialect, String sql, String description,
        List<String> tags) {

    public SavedQueryResponseDto(SavedQuery q) {
        this(q.getId(), q.getTitle(), q.getDialect(), q.getSql(), q.getDescription(), q.getTags());
    }
}
