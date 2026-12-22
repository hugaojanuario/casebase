package dev.casebase.events;

import java.util.Arrays;
import java.util.List;

public enum EventType {

    CASE_REGISTERED("case.registered", CaseRegistered.class),
    DOCUMENT_REGISTERED("document.registered", DocumentRegistered.class),
    REPO_SYNC_REQUESTED("repo.sync-requested", RepoSyncRequested.class),
    REPO_UPDATED("repo.updated", RepoUpdated.class),
    REINDEX_REQUESTED("reindex.requested", ReindexRequested.class),
    TICKET_OPENED("ticket.opened", TicketOpened.class),
    TICKET_TRIAGED("ticket.triaged", TicketTriaged.class);

    public static final int VERSION = 1;
    public static final String DLQ_SUFFIX = ".dlq";

    private final String value;
    private final Class<? extends EventPayload> payload;

    EventType(String value, Class<? extends EventPayload> payload) {
        this.value = value;
        this.payload = payload;
    }

    public static EventType of(EventPayload payload) {
        return Arrays.stream(values()).filter(t -> t.payload == payload.getClass()).findFirst().orElseThrow();
    }

    public static EventType from(String value) {
        return Arrays.stream(values()).filter(t -> t.value.equals(value)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown event type: " + value));
    }

    public static List<String> topics() {
        return Arrays.stream(values()).map(EventType::topic).toList();
    }

    public String value() {
        return value;
    }

    public Class<? extends EventPayload> payload() {
        return payload;
    }

    public String topic() {
        return "casebase." + value + ".v" + VERSION;
    }

    public String dlq() {
        return topic() + DLQ_SUFFIX;
    }
}
