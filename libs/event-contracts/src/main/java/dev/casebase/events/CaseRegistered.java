package dev.casebase.events;

import java.util.UUID;

public record CaseRegistered(UUID caseId) implements EventPayload {

    @Override
    public String key() {
        return caseId.toString();
    }
}
