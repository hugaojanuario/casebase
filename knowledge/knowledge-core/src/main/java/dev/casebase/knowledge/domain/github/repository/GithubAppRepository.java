package dev.casebase.knowledge.domain.github.repository;

import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class GithubAppRepository {

    public record GithubApp(long appId, String slug, String owner, String privateKey) {
    }

    private final JdbcClient jdbc;

    public GithubAppRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<GithubApp> find() {
        return jdbc.sql("select app_id, slug, owner, private_key from github_app").query((rs, i) ->
            new GithubApp(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4))).optional();
    }

    public void save(GithubApp app) {
        jdbc.sql("""
            insert into github_app (app_id, slug, owner, private_key) values (:appId, :slug, :owner, :key)
            on conflict (id) do update set app_id = excluded.app_id, slug = excluded.slug, owner = excluded.owner,
                private_key = excluded.private_key, created_at = now()
            """).param("appId", app.appId()).param("slug", app.slug()).param("owner", app.owner())
            .param("key", app.privateKey()).update();
    }

    public void delete() {
        jdbc.sql("delete from github_app").update();
    }
}
