package dev.casebase.knowledge.domain.profile.repository;

import java.util.Optional;

import dev.casebase.knowledge.domain.profile.dtos.PhotoDto;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PhotoRepository {

    private final JdbcClient jdbc;

    public PhotoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<PhotoDto> find(String owner) {
        return jdbc.sql("select content_type, content from profile_photos where owner = :owner").param("owner", owner)
            .query((rs, i) -> new PhotoDto(rs.getString(1), rs.getBytes(2))).optional();
    }

    public void save(String owner, PhotoDto photo) {
        jdbc.sql("""
            insert into profile_photos (owner, content_type, content) values (:owner, :type, :content)
            on conflict (owner) do update
            set content_type = excluded.content_type, content = excluded.content, updated_at = now()
            """).param("owner", owner).param("type", photo.contentType()).param("content", photo.content()).update();
    }

    public void delete(String owner) {
        jdbc.sql("delete from profile_photos where owner = :owner").param("owner", owner).update();
    }
}
