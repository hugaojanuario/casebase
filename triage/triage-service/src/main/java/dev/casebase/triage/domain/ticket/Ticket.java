package dev.casebase.triage.domain.ticket;

import dev.casebase.commons.entity.BaseEntity;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "tickets")
public class Ticket extends BaseEntity {

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Column(name = "repo")
    private String repo;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, updatable = false)
    private TicketSource source;

    @Column(name = "external_ref", updatable = false)
    private String externalRef;

    protected Ticket() {
    }

    public Ticket(TicketSource source, String externalRef) {
        this.source = source;
        this.externalRef = externalRef;
    }

    public void describe(String description, String repo) {
        this.description = description;
        this.repo = repo;
    }

    public String getDescription() {
        return description;
    }

    public String getRepo() {
        return repo;
    }

    public TicketSource getSource() {
        return source;
    }

    public String getExternalRef() {
        return externalRef;
    }
}
