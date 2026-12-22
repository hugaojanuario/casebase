package dev.casebase.triage.domain.ticket.repository;

import java.util.Optional;
import java.util.UUID;

import dev.casebase.triage.domain.ticket.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    Optional<Ticket> findByExternalRef(String externalRef);
}
