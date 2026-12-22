package dev.casebase.triage.domain.triage.service;

import java.util.UUID;

import dev.casebase.commons.exception.NotFoundException;
import dev.casebase.triage.domain.ticket.Ticket;
import dev.casebase.triage.domain.ticket.dtos.TicketRequestDto;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.ticket.service.TicketService;
import dev.casebase.triage.domain.triage.Triage;
import dev.casebase.triage.domain.triage.TriageResult;
import dev.casebase.triage.domain.triage.repository.TriageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/** No transaction here on purpose: the model takes seconds and must not hold a database connection. */
@Service
public class TriageService {

    private final TicketService tickets;
    private final TriagePipeline pipeline;
    private final TriageRepository triages;
    private final TriageMeters meters;

    public TriageService(TicketService tickets, TriagePipeline pipeline, TriageRepository triages,
            TriageMeters meters) {
        this.tickets = tickets;
        this.pipeline = pipeline;
        this.triages = triages;
        this.meters = meters;
    }

    public Triage triage(TicketRequestDto dto, TicketSource source) {
        return triage(tickets.save(dto, source));
    }

    /** Safe to repeat: a ticket that already has a triage is left as it is. */
    public void triageOnce(UUID ticketId) {
        if (!triages.existsByTicketId(ticketId)) {
            triage(tickets.get(ticketId));
        }
    }

    public Triage get(UUID id) {
        return triages.findById(id).orElseThrow(() -> new NotFoundException("Triage", id));
    }

    public Page<Triage> list(UUID ticketId, Pageable pageable) {
        return ticketId == null ? triages.findAll(pageable) : triages.findByTicketId(ticketId, pageable);
    }

    private Triage triage(Ticket ticket) {
        TriageResult result = pipeline.run(ticket.getDescription(), ticket.getRepo());
        meters.record(result);
        return triages.save(new Triage(ticket, result));
    }
}
