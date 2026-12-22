package dev.casebase.events;

import java.time.Instant;
import java.util.UUID;

public record EventEnvelope<T>(UUID eventId, String type, int version, Instant occurredAt, T payload) {

    public static <T extends EventPayload> EventEnvelope<T> of(T payload) {
        return new EventEnvelope<>(UUID.randomUUID(), EventType.of(payload).value(), EventType.VERSION, Instant.now(),
            payload);
    }
}
