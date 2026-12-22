package dev.casebase.knowledge.domain.supportcase;

import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.knowledge.infra.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "case_queries")
public class CaseQuery extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false, updatable = false)
    private SupportCase supportCase;

    @Enumerated(EnumType.STRING)
    @Column(name = "dialect")
    private DatabaseKind dialect;

    @Column(name = "sql", nullable = false, columnDefinition = "text")
    private String sql;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    protected CaseQuery() {
    }

    CaseQuery(SupportCase supportCase, DatabaseKind dialect, String sql, String description) {
        this.supportCase = supportCase;
        this.dialect = dialect;
        this.sql = sql;
        this.description = description;
    }

    public DatabaseKind getDialect() {
        return dialect;
    }

    public String getSql() {
        return sql;
    }

    public String getDescription() {
        return description;
    }
}
