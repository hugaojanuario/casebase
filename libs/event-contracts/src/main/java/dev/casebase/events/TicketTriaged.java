package dev.casebase.events;

import java.util.UUID;

public record TicketTriaged(UUID ticketId) implements EventPayload {

    @Override
    public String key() {
        return ticketId.toString();
    }
}
