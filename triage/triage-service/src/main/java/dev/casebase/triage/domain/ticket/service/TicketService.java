package dev.casebase.triage.domain.ticket.service;

import java.util.UUID;

import dev.casebase.commons.exception.ForbiddenException;
import dev.casebase.commons.exception.NotFoundException;
import dev.casebase.commons.redaction.Redactor;
import dev.casebase.commons.security.Caller;
import dev.casebase.commons.security.CallerContext;
import dev.casebase.triage.domain.ticket.Ticket;
import dev.casebase.triage.domain.ticket.dtos.TicketRequestDto;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.ticket.repository.TicketRepository;
import dev.casebase.triage.infra.github.GithubProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {

    private final TicketRepository tickets;
    private final Redactor redactor;
    private final GithubProperties github;

    public TicketService(TicketRepository tickets, Redactor redactor, GithubProperties github) {
        this.tickets = tickets;
        this.redactor = redactor;
        this.github = github;
    }

    /** The same external reference updates the ticket instead of creating another one. */
    @Transactional
    public Ticket save(TicketRequestDto dto, TicketSource source) {
        String externalRef = dto.externalRef() == null || dto.externalRef().isBlank() ? null : dto.externalRef().strip();
        refuseForgedIssue(externalRef, source);
        Ticket ticket = externalRef == null ? new Ticket(source, null)
            : tickets.findByExternalRef(externalRef).orElseGet(() -> new Ticket(source, externalRef));
        ticket.describe(redactor.redact(dto.description().strip()),
            dto.repo() == null || dto.repo().isBlank() ? null : dto.repo().strip());
        return tickets.save(ticket);
    }

    /**
     * The triage of a GitHub ticket is published in its issue. With a personal key, anyone could write the ticket of an
     * issue before the webhook and choose what the server comments with its token.
     */
    private void refuseForgedIssue(String externalRef, TicketSource source) {
        Caller caller = CallerContext.current();
        boolean issue = externalRef != null && github.accepts(externalRef.split("#", 2)[0]);
        if (caller != null && !caller.admin() && (issue || source == TicketSource.GITHUB)) {
            throw new ForbiddenException("Only GitHub or the key of the installation can write the ticket of an issue.");
        }
    }

    @Transactional(readOnly = true)
    public Ticket get(UUID id) {
        return tickets.findById(id).orElseThrow(() -> new NotFoundException("Ticket", id));
    }
}
