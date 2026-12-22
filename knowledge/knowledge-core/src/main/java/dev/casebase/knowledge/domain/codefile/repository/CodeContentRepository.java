package dev.casebase.knowledge.domain.codefile.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CodeContentRepository {

    private final JdbcClient jdbc;

    public CodeContentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void save(UUID fileId, String content) {
        jdbc.sql("""
            insert into code_contents (code_file_id, content) values (?, ?)
            on conflict (code_file_id) do update set content = excluded.content
            where code_contents.content <> excluded.content
            """).params(fileId, content).update();
    }

    public Optional<String> find(String repo, String path) {
        return jdbc.sql("""
            select c.content from code_contents c join code_files f on f.id = c.code_file_id
            where f.repo = ? and f.path = ?
            """).params(repo, path).query(String.class).optional();
    }
}
