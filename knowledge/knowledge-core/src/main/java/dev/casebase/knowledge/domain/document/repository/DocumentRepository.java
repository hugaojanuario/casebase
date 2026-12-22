package dev.casebase.knowledge.domain.document.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import dev.casebase.knowledge.domain.document.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    @Query("select d from Document d where d.path = :path and (d.repo = :repo or d.repo is null and :repo is null)")
    Optional<Document> find(String repo, String path);

    @Query("select d.id from Document d where d.repo = :repo")
    List<UUID> findIds(String repo);

    @Query("select d.id as id, d.path as path from Document d where d.repo = :repo")
    List<DocumentPath> findPaths(String repo);

    @Query("select d.id from Document d order by d.createdAt")
    List<UUID> findAllIds();

    boolean existsByIdAndUpdatedAt(UUID id, OffsetDateTime updatedAt);
}
