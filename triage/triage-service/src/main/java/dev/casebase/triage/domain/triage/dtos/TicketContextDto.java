package dev.casebase.triage.domain.triage.dtos;

import java.util.List;

import dev.casebase.triage.domain.triage.SimilarCase;
import dev.casebase.triage.domain.triage.SuspectFile;
import dev.casebase.triage.domain.triage.enums.Stack;
import dev.casebase.triage.infra.knowledge.CaseDetail;

public record TicketContextDto(Stack stack, List<CaseDetail> bestCases, List<SimilarCase> otherCases,
        List<SuspectFile> suspectFiles) {
}
