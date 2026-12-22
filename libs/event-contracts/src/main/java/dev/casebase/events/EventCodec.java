package dev.casebase.events;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

public final class EventCodec {

    private final JsonMapper json;

    public EventCodec(JsonMapper json) {
        this.json = json;
    }

    public String write(EventEnvelope<?> envelope) {
        return json.writeValueAsString(envelope);
    }

    /** Fails with {@link IllegalArgumentException}, which consumers treat as not worth retrying. */
    public <T extends EventPayload> EventEnvelope<T> read(String message, Class<T> payload) {
        try {
            JavaType type = json.getTypeFactory().constructParametricType(EventEnvelope.class, payload);
            EventEnvelope<T> envelope = json.readValue(message, type);
            if (envelope == null || envelope.eventId() == null || envelope.payload() == null) {
                throw new IllegalArgumentException("Event without id or payload");
            }
            if (EventType.from(envelope.type()).payload() != payload || envelope.version() != EventType.VERSION) {
                throw new IllegalArgumentException("Unexpected event: " + envelope.type() + " v" + envelope.version());
            }
            return envelope;
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Invalid event: " + e.getOriginalMessage(), e);
        }
    }
}
