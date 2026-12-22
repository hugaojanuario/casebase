package dev.casebase.knowledge.domain.codefile.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.codefile.CodeFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CodeFileRepository extends JpaRepository<CodeFile, UUID> {

    List<CodeFile> findByRepoAndPathIn(String repo, Collection<String> paths);

    @Query("select f.id from CodeFile f where f.repo = :repo")
    List<UUID> findIds(String repo);

    long countByRepo(String repo);
}
