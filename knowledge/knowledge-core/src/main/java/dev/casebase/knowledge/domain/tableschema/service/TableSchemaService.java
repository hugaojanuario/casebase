package dev.casebase.knowledge.domain.tableschema.service;

import java.util.List;

import dev.casebase.knowledge.domain.tableschema.TableColumn;
import dev.casebase.knowledge.domain.tableschema.TableSchema;
import dev.casebase.knowledge.domain.tableschema.dtos.TableSchemaRequestDto;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.knowledge.domain.tableschema.repository.TableSchemaRepository;
import dev.casebase.knowledge.infra.exception.NotFoundException;
import dev.casebase.knowledge.infra.redaction.Redactor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TableSchemaService {

    private final TableSchemaRepository schemas;
    private final Redactor redactor;

    public TableSchemaService(TableSchemaRepository schemas, Redactor redactor) {
        this.schemas = schemas;
        this.redactor = redactor;
    }

    @Transactional(readOnly = true)
    public Page<TableSchema> list(DatabaseKind databaseKind, Pageable pageable) {
        return schemas.list(databaseKind, pageable);
    }

    /** {@code database} is the database kind (ORACLE) or the owner (HR). */
    @Transactional(readOnly = true)
    public List<TableSchema> find(String database, String tableName) {
        List<TableSchema> found = schemas.find(database.strip(), tableName.strip());
        if (found.isEmpty()) {
            throw new NotFoundException("Table", database + "." + tableName);
        }
        return found;
    }

    @Transactional
    public TableSchema register(TableSchemaRequestDto dto) {
        String owner = redactor.redact(dto.owner());
        String tableName = redactor.redact(dto.tableName());
        TableSchema t = schemas
            .findByDatabaseKindAndOwnerIgnoreCaseAndTableNameIgnoreCase(dto.databaseKind(), owner, tableName)
            .orElseGet(() -> new TableSchema(dto.databaseKind(), owner, tableName));
        t.describe(redactor.redact(dto.description()), dto.columns().stream()
            .map(c -> new TableColumn(redactor.redact(c.name()), c.type(), c.nullable(), redactor.redact(c.description())))
            .toList());
        return schemas.save(t);
    }
}
