package dev.casebase.knowledge.domain.module.dtos;

import java.util.List;

import dev.casebase.knowledge.domain.supportcase.dtos.CaseQueryDto;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseSummaryDto;

public record ModuleContextDto(ModuleResponseDto module, List<CaseSummaryDto> recentCases, List<CaseQueryDto> queries) {
}
