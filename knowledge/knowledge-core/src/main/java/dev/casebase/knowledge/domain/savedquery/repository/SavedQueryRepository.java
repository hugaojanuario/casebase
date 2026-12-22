package dev.casebase.knowledge.domain.savedquery.repository;

import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.savedquery.SavedQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

public interface SavedQueryRepository extends JpaRepository<SavedQuery, UUID> {

    @NativeQuery("""
        select q.* from knowledge.saved_queries q, knowledge.any_term_query(:query) tsq
        where q.tsv @@ tsq and (cast(:dialect as text) is null or q.dialect = cast(:dialect as text))
        order by ts_rank_cd(q.tsv, tsq, 1) desc, q.id
        limit :limit
        """)
    List<SavedQuery> search(String query, String dialect, int limit);
}
