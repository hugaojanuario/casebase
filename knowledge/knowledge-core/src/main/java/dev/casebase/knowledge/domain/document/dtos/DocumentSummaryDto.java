package dev.casebase.knowledge.domain.document.dtos;

import java.time.OffsetDateTime;
import java.util.UUID;

import dev.casebase.knowledge.domain.document.Document;

public record DocumentSummaryDto(UUID id, String repo, String path, String title, OffsetDateTime updatedAt) {

    public DocumentSummaryDto(Document d) {
        this(d.getId(), d.getRepo(), d.getPath(), d.getTitle(), d.getUpdatedAt());
    }
}
