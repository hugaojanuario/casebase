package dev.casebase.triage.domain.ticket.dtos;

import java.time.OffsetDateTime;
import java.util.UUID;

import dev.casebase.triage.domain.ticket.Ticket;
import dev.casebase.triage.domain.ticket.enums.TicketSource;

public record TicketResponseDto(UUID id, String externalRef, String repo, TicketSource source, String description,
        OffsetDateTime createdAt) {

    public TicketResponseDto(Ticket t) {
        this(t.getId(), t.getExternalRef(), t.getRepo(), t.getSource(), t.getDescription(), t.getCreatedAt());
    }
}
