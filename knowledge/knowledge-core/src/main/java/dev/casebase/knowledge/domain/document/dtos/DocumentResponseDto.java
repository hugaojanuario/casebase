package dev.casebase.knowledge.domain.document.dtos;

import java.time.OffsetDateTime;
import java.util.UUID;

import dev.casebase.knowledge.domain.document.Document;

public record DocumentResponseDto(UUID id, String repo, String path, String title, String content, String registeredBy,
        OffsetDateTime updatedAt) {

    public DocumentResponseDto(Document d) {
        this(d.getId(), d.getRepo(), d.getPath(), d.getTitle(), d.getContent(), d.getRegisteredBy(), d.getUpdatedAt());
    }
}
