package dev.casebase.knowledge.domain.tableschema.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import dev.casebase.knowledge.domain.tableschema.TableSchema;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TableSchemaRepository extends JpaRepository<TableSchema, UUID> {

    Optional<TableSchema> findByDatabaseKindAndOwnerIgnoreCaseAndTableNameIgnoreCase(DatabaseKind databaseKind,
            String owner, String tableName);

    @Query("""
        select t from TableSchema t
        where lower(t.tableName) = lower(:tableName)
          and (lower(cast(t.databaseKind as string)) = lower(:database) or lower(t.owner) = lower(:database))
        order by t.databaseKind, t.owner
        """)
    List<TableSchema> find(String database, String tableName);

    @Query("select t from TableSchema t where :databaseKind is null or t.databaseKind = :databaseKind")
    Page<TableSchema> list(DatabaseKind databaseKind, Pageable pageable);
}
