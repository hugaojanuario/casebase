package dev.casebase.knowledge.domain.supportcase.dtos;

import dev.casebase.knowledge.domain.supportcase.CaseQuery;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import jakarta.validation.constraints.NotBlank;

public record CaseQueryDto(DatabaseKind dialect, @NotBlank String sql, String description) {

    public CaseQueryDto(CaseQuery q) {
        this(q.getDialect(), q.getSql(), q.getDescription());
    }
}
