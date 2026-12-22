package dev.casebase.events;

public record RepoUpdated(String repo) implements EventPayload {

    @Override
    public String key() {
        return repo;
    }
}
