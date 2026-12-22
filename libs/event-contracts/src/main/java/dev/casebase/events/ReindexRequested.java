package dev.casebase.events;

import java.util.UUID;

public record ReindexRequested(UUID sourceId) implements EventPayload {

    @Override
    public String key() {
        return sourceId.toString();
    }
}
