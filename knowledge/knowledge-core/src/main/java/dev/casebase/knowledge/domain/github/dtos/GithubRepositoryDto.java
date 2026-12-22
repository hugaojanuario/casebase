package dev.casebase.knowledge.domain.github.dtos;

public record GithubRepositoryDto(String name, String url, boolean hidden, boolean archived, boolean registered) {
}
