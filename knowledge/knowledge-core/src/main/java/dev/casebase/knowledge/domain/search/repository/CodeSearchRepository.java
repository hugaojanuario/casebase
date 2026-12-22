package dev.casebase.knowledge.domain.search.repository;

import java.util.List;

import dev.casebase.knowledge.domain.codefile.dtos.CodeSearchResultDto;
import dev.casebase.knowledge.domain.search.QueryVector;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CodeSearchRepository {

    /**
     * Whole tickets are searched here, so the query has hundreds of words. Without "materialized" PostgreSQL parses
     * them again for each file, and ts_rank_cd is over ten times slower than ts_rank with that many words.
     */
    private static final String SEARCH = """
        with q as materialized (select any_term_query(:query) as tsq),
        text_hits as (
            select c.source_id as id, row_number() over (order by ts_rank(c.tsv, q.tsq, 1) desc, c.source_id) as position
            from chunks c, q
            where :useText and c.source_type = 'CODE_FILE' and c.tsv @@ q.tsq
              and (cast(:repo as text) is null or c.metadata ->> 'repo' = :repo)
            order by position limit 50
        ),
        nearest as (
            select source_id, embedding <=> cast(:vector as vector) as distance
            from chunks
            where :useVector and source_type = 'CODE_FILE' and embedding_model = :model
              and (cast(:repo as text) is null or metadata ->> 'repo' = :repo)
            order by distance limit 50
        ),
        vector_hits as (
            select source_id as id, row_number() over (order by distance, source_id) as position from nearest
        ),
        fused as (
            select id, sum(1.0 / (60 + position)) as score
            from (select * from text_hits union all select * from vector_hits) hits
            group by id order by score desc, id limit :limit
        )
        select f.repo, f.path, f.language, f.summary, fused.score
        from fused join code_files f on f.id = fused.id
        order by fused.score desc, f.path
        """;

    private final JdbcClient jdbc;

    public CodeSearchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CodeSearchResultDto> search(String query, QueryVector vector, String repo, SearchMode mode, int limit) {
        VectorScan.prepare(jdbc);
        return jdbc.sql(SEARCH)
            .param("query", query)
            .param("useText", mode.usesText())
            .param("useVector", vector.literal() != null)
            .param("vector", vector.literal())
            .param("model", vector.model())
            .param("repo", repo)
            .param("limit", limit)
            .query((rs, i) -> new CodeSearchResultDto(rs.getString("repo"), rs.getString("path"),
                rs.getString("language"), rs.getString("summary"), rs.getDouble("score")))
            .list();
    }
}
