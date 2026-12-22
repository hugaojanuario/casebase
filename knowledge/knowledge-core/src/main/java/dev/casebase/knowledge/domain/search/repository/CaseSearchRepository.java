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

    /**
     * Reciprocal Rank Fusion: each list adds weight / (60 + position), so scores of different scales never mix. Cases
     * still waiting for their vectors are matched by all the words, or they would be invisible until then.
     */
    private static final String SEARCH = """
        with q as materialized (select any_term_query(:text) as tsq, any_term_query(:query) as every_word),
        text_hits as (
            select c.id, row_number() over (order by ts_rank_cd(c.tsv,
                       case when c.status = 'REGISTERED' then q.every_word else q.tsq end, 1) desc, c.id) as position
            from cases c, q
            where :useText and (c.tsv @@ q.tsq or c.status = 'REGISTERED' and c.tsv @@ q.every_word)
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
            select id, sum(weight / (60 + position)) as score
            from (select id, position, 0.5 as weight from text_hits
                  union all select id, position, 1.0 from vector_hits) hits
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

    public List<CaseSearchResultDto> search(String query, String text, QueryVector vector, Stack stack, SearchMode mode, int limit) {
        VectorScan.prepare(jdbc);
        return jdbc.sql(SEARCH)
            .param("query", query)
            .param("text", text)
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
