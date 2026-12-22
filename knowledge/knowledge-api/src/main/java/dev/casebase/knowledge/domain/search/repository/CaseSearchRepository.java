package dev.casebase.knowledge.domain.search.repository;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.search.dtos.CaseSearchResultDto;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CaseSearchRepository {

    private final JdbcClient jdbc;

    public CaseSearchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CaseSearchResultDto> fullText(String query, Stack stack, int limit) {
        return jdbc.sql("""
            with q as (select any_term_query(:query) as tsq)
            select c.id, c.external_ref, c.title, c.stack, c.files_changed,
                   left(coalesce(c.root_cause, c.symptom), 400) as summary,
                   ts_rank_cd(c.tsv, q.tsq, 1) as score
            from cases c, q
            where c.tsv @@ q.tsq and (cast(:stack as text) is null or c.stack @> array[cast(:stack as text)])
            order by score desc, c.resolved_at desc nulls last, c.id
            limit :limit
            """)
            .param("query", query)
            .param("stack", stack == null ? null : stack.name())
            .param("limit", limit)
            .query((rs, i) -> new CaseSearchResultDto(rs.getObject("id", UUID.class), rs.getString("external_ref"),
                rs.getString("title"), Stack.parse(Arrays.asList((String[]) rs.getArray("stack").getArray())),
                rs.getString("summary"), Arrays.asList((String[]) rs.getArray("files_changed").getArray()),
                rs.getDouble("score")))
            .list();
    }
}
