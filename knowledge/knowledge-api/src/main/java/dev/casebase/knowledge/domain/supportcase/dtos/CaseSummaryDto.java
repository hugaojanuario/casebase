package dev.casebase.knowledge.domain.supportcase.dtos;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.enums.CaseStatus;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;

public record CaseSummaryDto(UUID id, String externalRef, String title, List<Stack> stack, CaseStatus status,
        LocalDate resolvedAt) {

    public CaseSummaryDto(SupportCase c) {
        this(c.getId(), c.getExternalRef(), c.getTitle(), c.getStack(), c.getStatus(), c.getResolvedAt());
    }
}
