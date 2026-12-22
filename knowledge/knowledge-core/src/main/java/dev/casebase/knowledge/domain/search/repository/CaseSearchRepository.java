package dev.casebase.knowledge.domain.search.repository;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.search.QueryVector;
import dev.casebase.knowledge.domain.search.dtos.CaseSearchResultDto;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CaseSearchRepository {

    /** Reciprocal Rank Fusion: each list adds 1 / (60 + position), so scores of different scales never mix. */
    private static final String SEARCH = """
        with q as (select any_term_query(:query) as tsq),
        text_hits as (
            select c.id, row_number() over (order by ts_rank_cd(c.tsv, q.tsq, 1) desc, c.id) as position
            from cases c, q
            where :useText and c.tsv @@ q.tsq
              and (cast(:stack as text) is null or c.stack @> array[cast(:stack as text)])
            order by position limit 50
        ),
        nearest as (
            select source_id, embedding <=> cast(:vector as vector) as distance
            from chunks
            where :useVector and source_type = 'CASE' and embedding_model = :model
              and (cast(:stack as text) is null
                   or metadata @> jsonb_build_object('stack', jsonb_build_array(cast(:stack as text))))
            order by distance limit 150
        ),
        vector_hits as (
            select source_id as id, row_number() over (order by min(distance), source_id) as position
            from nearest group by source_id order by position limit 50
        ),
        fused as (
            select id, sum(1.0 / (60 + position)) as score
            from (select * from text_hits union all select * from vector_hits) hits
            group by id order by score desc, id limit :limit
        )
        select c.id, c.external_ref, c.title, c.stack, c.files_changed,
               left(coalesce(c.root_cause, c.symptom), 400) as summary, fused.score
        from fused join cases c on c.id = fused.id
        order by fused.score desc, c.id
        """;

    private final JdbcClient jdbc;

    public CaseSearchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CaseSearchResultDto> search(String query, QueryVector vector, Stack stack, SearchMode mode, int limit) {
        VectorScan.prepare(jdbc);
        return jdbc.sql(SEARCH)
            .param("query", query)
            .param("useText", mode.usesText())
            .param("useVector", vector.literal() != null)
            .param("vector", vector.literal())
            .param("model", vector.model())
            .param("stack", stack == null ? null : stack.name())
            .param("limit", limit)
            .query((rs, i) -> new CaseSearchResultDto(rs.getObject("id", UUID.class), rs.getString("external_ref"),
                rs.getString("title"), Stack.parse(Arrays.asList((String[]) rs.getArray("stack").getArray())),
                rs.getString("summary"), Arrays.asList((String[]) rs.getArray("files_changed").getArray()),
                rs.getDouble("score")))
            .list();
    }
}
