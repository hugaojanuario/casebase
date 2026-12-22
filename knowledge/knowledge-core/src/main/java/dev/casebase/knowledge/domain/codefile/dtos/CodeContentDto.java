package dev.casebase.knowledge.domain.codefile.dtos;

/** Lines are counted from 1. */
public record CodeContentDto(String repo, String path, int firstLine, int lastLine, int totalLines, String content) {
}
