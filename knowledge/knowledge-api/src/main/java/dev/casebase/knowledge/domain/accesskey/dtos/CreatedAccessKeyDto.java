package dev.casebase.knowledge.domain.accesskey.dtos;

import java.util.UUID;

/** The only moment the key itself is known. */
public record CreatedAccessKeyDto(UUID id, String name, String key) {
}
