package dev.casebase.events;

import java.util.UUID;

public record DocumentRegistered(UUID documentId) implements EventPayload {

    @Override
    public String key() {
        return documentId.toString();
    }
}
