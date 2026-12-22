package dev.casebase.events;

/** Payloads carry only ids. Consumers read the current state from its owner. */
public sealed interface EventPayload permits CaseRegistered, DocumentRegistered, RepoSyncRequested, RepoUpdated,
        ReindexRequested, TicketOpened, TicketTriaged {

    /** Kafka key: events of the same aggregate stay in order. */
    String key();
}
