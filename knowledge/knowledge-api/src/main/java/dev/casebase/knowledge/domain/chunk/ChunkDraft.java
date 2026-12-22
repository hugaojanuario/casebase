package dev.casebase.knowledge.domain.chunk;

import java.util.Map;
import java.util.UUID;

public record ChunkDraft(UUID sourceId, String content, Map<String, Object> metadata) {
}
