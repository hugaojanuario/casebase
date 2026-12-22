package dev.casebase.events;

import java.util.UUID;

public record TicketOpened(UUID ticketId) implements EventPayload {

    @Override
    public String key() {
        return ticketId.toString();
    }
}
