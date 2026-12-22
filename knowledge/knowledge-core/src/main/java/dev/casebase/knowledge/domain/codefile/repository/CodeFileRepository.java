package dev.casebase.knowledge.domain.codefile.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.codefile.CodeFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface CodeFileRepository extends JpaRepository<CodeFile, UUID> {

    List<CodeFile> findByRepoAndPathIn(String repo, Collection<String> paths);

    @Query("select f.id from CodeFile f where f.repo = :repo")
    List<UUID> findIds(String repo);

    @Query("select f.id as id, f.path as path from CodeFile f where f.repo = :repo")
    List<CodeFilePath> findPaths(String repo);

    @Query("select distinct f.repo from CodeFile f order by f.repo")
    List<String> findRepos();

    /** New or changed files that no search finds yet. */
    @NativeQuery("""
        select f.* from knowledge.code_files f
        where f.repo = :repo and not exists (
            select 1 from knowledge.chunks c
            where c.source_type = 'CODE_FILE' and c.source_id = f.id and c.created_at >= f.updated_at)
        order by f.path limit :limit
        """)
    List<CodeFile> findUnsearchable(String repo, int limit);

    /** Files without chunks of the current model, so an interrupted run continues from where it stopped. */
    @NativeQuery("""
        select f.* from knowledge.code_files f
        where f.repo = :repo and not exists (
            select 1 from knowledge.chunks c
            where c.source_type = 'CODE_FILE' and c.source_id = f.id and c.created_at >= f.updated_at
              and c.embedding_model is not distinct from cast(:model as text))
        order by f.path limit :limit
        """)
    List<CodeFile> findOutdated(String repo, String model, int limit);
}
