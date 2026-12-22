package dev.casebase.knowledge.domain.supportcase.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import dev.casebase.knowledge.domain.supportcase.SupportCase;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
