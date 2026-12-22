package dev.casebase.knowledge.domain.codefile.dtos;

public record CodeSearchResultDto(String repo, String path, String language, String summary, double score) {
}
