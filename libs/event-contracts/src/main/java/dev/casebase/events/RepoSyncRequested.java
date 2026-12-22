package dev.casebase.events;

import java.util.UUID;

public record RepoSyncRequested(UUID repositoryId) implements EventPayload {

    @Override
    public String key() {
        return repositoryId.toString();
    }
}
