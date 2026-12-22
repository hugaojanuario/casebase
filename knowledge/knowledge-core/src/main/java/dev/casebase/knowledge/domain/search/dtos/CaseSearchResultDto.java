package dev.casebase.knowledge.domain.search.dtos;

import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.supportcase.enums.Stack;

public record CaseSearchResultDto(UUID id, String externalRef, String title, List<Stack> stack, String summary,
        List<String> filesChanged, double score) {
}
