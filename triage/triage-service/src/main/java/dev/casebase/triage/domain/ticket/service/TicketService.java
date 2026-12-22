package dev.casebase.triage.domain.ticket.service;

import java.util.UUID;

import dev.casebase.commons.exception.NotFoundException;
import dev.casebase.commons.redaction.Redactor;
import dev.casebase.triage.domain.ticket.Ticket;
import dev.casebase.triage.domain.ticket.dtos.TicketRequestDto;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.ticket.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {

    private final TicketRepository tickets;
    private final Redactor redactor;

    public TicketService(TicketRepository tickets, Redactor redactor) {
        this.tickets = tickets;
        this.redactor = redactor;
    }

    /** The same external reference updates the ticket instead of creating another one. */
    @Transactional
    public Ticket save(TicketRequestDto dto, TicketSource source) {
        String externalRef = dto.externalRef() == null || dto.externalRef().isBlank() ? null : dto.externalRef().strip();
        Ticket ticket = externalRef == null ? new Ticket(source, null)
            : tickets.findByExternalRef(externalRef).orElseGet(() -> new Ticket(source, externalRef));
        ticket.describe(redactor.redact(dto.description().strip()),
            dto.repo() == null || dto.repo().isBlank() ? null : dto.repo().strip());
        return tickets.save(ticket);
    }

    @Transactional(readOnly = true)
    public Ticket get(UUID id) {
        return tickets.findById(id).orElseThrow(() -> new NotFoundException("Ticket", id));
    }
}
