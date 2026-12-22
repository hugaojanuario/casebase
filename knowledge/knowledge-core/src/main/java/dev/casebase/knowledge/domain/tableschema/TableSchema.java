package dev.casebase.knowledge.domain.tableschema;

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
@Table(name = "table_schemas")
public class TableSchema extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "database_kind", nullable = false, updatable = false)
    private DatabaseKind databaseKind;

    @Column(name = "owner", nullable = false, updatable = false)
    private String owner;

    @Column(name = "table_name", nullable = false, updatable = false)
    private String tableName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "columns", nullable = false, columnDefinition = "jsonb")
    private List<TableColumn> columns = List.of();

    @Column(name = "description", columnDefinition = "text")
    private String description;

    protected TableSchema() {
    }

    public TableSchema(DatabaseKind databaseKind, String owner, String tableName) {
        this.databaseKind = databaseKind;
        this.owner = owner;
        this.tableName = tableName;
    }

    public void describe(String description, List<TableColumn> columns) {
        this.description = description;
        this.columns = List.copyOf(columns);
    }

    public DatabaseKind getDatabaseKind() {
        return databaseKind;
    }

    public String getOwner() {
        return owner;
    }

    public String getTableName() {
        return tableName;
    }

    public List<TableColumn> getColumns() {
        return columns;
    }

    public String getDescription() {
        return description;
    }
}
