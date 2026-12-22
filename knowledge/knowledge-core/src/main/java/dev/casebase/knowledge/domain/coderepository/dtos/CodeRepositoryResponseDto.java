package dev.casebase.knowledge.domain.coderepository.dtos;

import java.time.OffsetDateTime;
import java.util.UUID;

import dev.casebase.knowledge.domain.coderepository.CodeRepository;
import dev.casebase.knowledge.domain.coderepository.enums.SyncStatus;

public record CodeRepositoryResponseDto(UUID id, String name, String url, String branch, SyncStatus status, String error,
        String commitId, int codeFiles, int documents, OffsetDateTime syncedAt) {

    public CodeRepositoryResponseDto(CodeRepository r) {
        this(r.getId(), r.getName(), r.getUrl(), r.getBranch(), r.getStatus(), r.getError(), r.getCommitId(),
            r.getCodeFiles(), r.getDocuments(), r.getSyncedAt());
    }
}
