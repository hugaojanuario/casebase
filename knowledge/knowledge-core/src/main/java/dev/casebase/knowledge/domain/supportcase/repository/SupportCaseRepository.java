package dev.casebase.knowledge.domain.supportcase.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import dev.casebase.knowledge.domain.supportcase.SupportCase;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SupportCaseRepository extends JpaRepository<SupportCase, UUID> {

    @Override
    @EntityGraph(attributePaths = {"module.system", "queries"})
    Optional<SupportCase> findById(UUID id);

    @EntityGraph(attributePaths = {"module.system", "queries"})
    Optional<SupportCase> findByExternalRef(String externalRef);

    @EntityGraph(attributePaths = {"module.system", "queries"})
    List<SupportCase> findByModuleIdOrderByResolvedAtDescCreatedAtDesc(UUID moduleId, Limit limit);

    @EntityGraph(attributePaths = "module.system")
    @Query("select c from SupportCase c where :moduleId is null or c.module.id = :moduleId")
    Page<SupportCase> list(UUID moduleId, Pageable pageable);

    @Query("select c.id from SupportCase c order by c.createdAt")
    List<UUID> findAllIds();

    /** Skips a case edited while it was being indexed: the newer version has its own indexing on the way. */
    @Modifying
    @Query("""
        update SupportCase c set c.status = dev.casebase.knowledge.domain.supportcase.enums.CaseStatus.INDEXED
        where c.id = :id and c.updatedAt = :seen
        """)
    int markIndexed(UUID id, OffsetDateTime seen);
}
