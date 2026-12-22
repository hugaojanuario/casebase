package dev.casebase.knowledge.domain.accesskey.dtos;

import java.time.OffsetDateTime;
import java.util.UUID;

import dev.casebase.knowledge.domain.accesskey.AccessKey;

public record AccessKeyResponseDto(UUID id, String name, OffsetDateTime createdAt, OffsetDateTime lastUsedAt,
        OffsetDateTime revokedAt) {

    public AccessKeyResponseDto(AccessKey k) {
        this(k.getId(), k.getName(), k.getCreatedAt(), k.getLastUsedAt(), k.getRevokedAt());
    }
}
