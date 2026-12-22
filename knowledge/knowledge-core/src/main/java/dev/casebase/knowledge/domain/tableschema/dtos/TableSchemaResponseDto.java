package dev.casebase.knowledge.domain.tableschema.dtos;

import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.tableschema.TableColumn;
import dev.casebase.knowledge.domain.tableschema.TableSchema;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;

public record TableSchemaResponseDto(UUID id, DatabaseKind databaseKind, String owner, String tableName,
        String description, List<TableColumn> columns) {

    public TableSchemaResponseDto(TableSchema t) {
        this(t.getId(), t.getDatabaseKind(), t.getOwner(), t.getTableName(), t.getDescription(), t.getColumns());
    }
}
