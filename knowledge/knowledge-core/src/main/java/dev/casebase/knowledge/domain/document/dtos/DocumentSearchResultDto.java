package dev.casebase.knowledge.domain.document.dtos;

import java.util.UUID;

public record DocumentSearchResultDto(UUID id, String repo, String path, String title, String excerpt, double score) {
}
