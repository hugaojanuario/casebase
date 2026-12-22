package dev.casebase.knowledge.domain.supportcase.dtos;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.enums.CaseSource;
import dev.casebase.knowledge.domain.supportcase.enums.CaseStatus;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;

public record CaseResponseDto(UUID id, String externalRef, String system, String module, List<Stack> stack,
        List<String> tags, CaseStatus status, CaseSource source, LocalDate resolvedAt, String title, String symptom,
        String rootCause, String solution, List<String> filesChanged, List<CaseQueryDto> queries, String lessons,
        String registeredBy) {

    public CaseResponseDto(SupportCase c) {
        this(c.getId(), c.getExternalRef(), c.getModule() == null ? null : c.getModule().getSystem().getName(),
            c.getModule() == null ? null : c.getModule().getName(), c.getStack(), c.getTags(), c.getStatus(),
            c.getSource(), c.getResolvedAt(), c.getTitle(), c.getSymptom(), c.getRootCause(), c.getSolution(),
            c.getFilesChanged(), c.getQueries().stream().map(CaseQueryDto::new).toList(), c.getLessons(),
            c.getRegisteredBy());
    }
}
