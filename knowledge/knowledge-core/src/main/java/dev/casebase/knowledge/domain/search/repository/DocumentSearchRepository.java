package dev.casebase.knowledge.domain.search.repository;

import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.document.dtos.DocumentSearchResultDto;
import dev.casebase.knowledge.domain.search.QueryVector;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DocumentSearchRepository {

    /** Same fusion as cases. The excerpt is the best chunk of each document. */
    private static final String SEARCH = """
        with q as materialized (select any_term_query(:text) as tsq),
        text_hits as (
            select c.id, row_number() over (order by ts_rank(c.tsv, q.tsq, 1) desc, c.id) as position
            from chunks c, q
            where :useText and c.source_type = 'DOCUMENT' and c.tsv @@ q.tsq
            order by position limit 50
        ),
        nearest as (
            select id, embedding <=> cast(:vector as vector) as distance
            from chunks
            where :useVector and source_type = 'DOCUMENT' and embedding_model = :model
            order by distance limit 50
        ),
        vector_hits as (
            select id, row_number() over (order by distance, id) as position from nearest
        ),
        fused as (
            select id, sum(weight / (60 + position)) as score
            from (select id, position, 0.5 as weight from text_hits
                  union all select id, position, 1.0 from vector_hits) hits
            group by id
        ),
        best as (
            select distinct on (c.source_id) c.source_id, c.content, fused.score
            from fused join chunks c on c.id = fused.id order by c.source_id, fused.score desc, c.id
        )
        select d.id, d.repo, d.path, d.title, left(best.content, 600) as excerpt, best.score
        from best join documents d on d.id = best.source_id
        order by best.score desc, d.id limit :limit
        """;

    private final JdbcClient jdbc;

    public DocumentSearchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<DocumentSearchResultDto> search(String text, QueryVector vector, SearchMode mode, int limit) {
        VectorScan.prepare(jdbc);
        return jdbc.sql(SEARCH)
            .param("text", text)
            .param("useText", mode.usesText())
            .param("useVector", vector.literal() != null)
            .param("vector", vector.literal())
            .param("model", vector.model())
            .param("limit", limit)
            .query((rs, i) -> new DocumentSearchResultDto(rs.getObject("id", UUID.class), rs.getString("repo"),
                rs.getString("path"), rs.getString("title"), rs.getString("excerpt"), rs.getDouble("score")))
            .list();
    }
}
