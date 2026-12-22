package dev.casebase.knowledge.domain.savedquery;

import java.util.List;

import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.knowledge.infra.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "saved_queries")
public class SavedQuery extends BaseEntity {

    @Column(name = "title", nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "dialect", nullable = false)
    private DatabaseKind dialect;

    @Column(name = "sql", nullable = false, columnDefinition = "text")
    private String sql;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "tags", nullable = false, columnDefinition = "text[]")
    private List<String> tags = List.of();

    protected SavedQuery() {
    }

    public SavedQuery(String title, DatabaseKind dialect, String sql, String description, List<String> tags) {
        this.title = title;
        this.dialect = dialect;
        this.sql = sql;
        this.description = description;
        this.tags = List.copyOf(tags);
    }

    public String getTitle() {
        return title;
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

    public List<String> getTags() {
        return tags;
    }
}
