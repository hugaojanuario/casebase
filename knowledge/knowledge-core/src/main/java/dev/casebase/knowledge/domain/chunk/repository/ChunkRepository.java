package dev.casebase.knowledge.domain.chunk.repository;

import java.sql.Types;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.chunk.ChunkDraft;
import dev.casebase.knowledge.domain.chunk.enums.SourceType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/** Plain JDBC: the vector goes as text ({@code [x,y,...]}) with a cast, without a custom Hibernate type. */
@Repository
public class ChunkRepository {

    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    public ChunkRepository(JdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public void delete(SourceType type, Collection<UUID> sourceIds) {
        jdbc.update("delete from chunks where source_type = ? and source_id = any (?)", type.name(),
            sourceIds.toArray(UUID[]::new));
    }

    public void insert(SourceType type, List<ChunkDraft> chunks, List<float[]> vectors, String model) {
        List<Object[]> rows = new java.util.ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            ChunkDraft c = chunks.get(i);
            rows.add(new Object[] {type.name(), c.sourceId(), c.content(), vectors == null ? null : literal(vectors.get(i)),
                vectors == null ? null : model, json.writeValueAsString(c.metadata())});
        }
        jdbc.batchUpdate("""
            insert into chunks (source_type, source_id, content, embedding, embedding_model, metadata)
            values (?, ?, ?, cast(? as vector), ?, cast(? as jsonb))
            """, rows, new int[] {Types.VARCHAR, Types.OTHER, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR});
    }

    public static String literal(float[] vector) {
        StringBuilder sb = new StringBuilder(vector.length * 10).append('[');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(vector[i]);
        }
        return sb.append(']').toString();
    }
}
