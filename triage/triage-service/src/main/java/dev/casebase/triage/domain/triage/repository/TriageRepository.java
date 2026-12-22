package dev.casebase.triage.domain.triage.repository;

import java.util.UUID;

import dev.casebase.triage.domain.triage.Triage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TriageRepository extends JpaRepository<Triage, UUID> {

    boolean existsByTicketId(UUID ticketId);

    Page<Triage> findByTicketId(UUID ticketId, Pageable pageable);
}
