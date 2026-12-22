package dev.casebase.knowledge.domain.admin.repository;

import dev.casebase.knowledge.domain.admin.dtos.StatusDto.ContentDto;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class StatusRepository {

    private static final String COUNT = """
        select (select count(*) from cases), (select count(*) from cases where status = 'REGISTERED'),
               (select count(*) from documents),
               (select count(*) from documents d where not exists (select 1 from chunks c
                   where c.source_type = 'DOCUMENT' and c.source_id = d.id and c.created_at >= d.updated_at
                   and c.embedding_model is not distinct from cast(:model as text))),
               (select count(*) from repositories), (select count(*) from code_files),
               (select count(*) from code_files f where not exists (select 1 from chunks c
                   where c.source_type = 'CODE_FILE' and c.source_id = f.id and c.created_at >= f.updated_at
                   and c.embedding_model is not distinct from cast(:model as text))),
               (select count(*) from table_schemas), (select count(*) from saved_queries)
        """;

    private final JdbcClient jdbc;

    public StatusRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public ContentDto count(String model) {
        return jdbc.sql(COUNT).param("model", model).query((rs, i) -> new ContentDto(rs.getLong(1), rs.getLong(2),
            rs.getLong(3), rs.getLong(4), rs.getLong(5), rs.getLong(6), rs.getLong(7), rs.getLong(8), rs.getLong(9))).single();
    }
}
