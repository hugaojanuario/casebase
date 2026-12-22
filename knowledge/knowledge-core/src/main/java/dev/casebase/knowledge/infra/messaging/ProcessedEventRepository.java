package dev.casebase.knowledge.infra.messaging;

import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ProcessedEventRepository {

    private final JdbcClient jdbc;

    public ProcessedEventRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean exists(UUID eventId, String consumer) {
        return jdbc.sql("select exists (select 1 from processed_events where event_id = ? and consumer = ?)")
            .params(eventId, consumer).query(Boolean.class).single();
    }

    public void save(UUID eventId, String consumer) {
        jdbc.sql("insert into processed_events (event_id, consumer) values (?, ?) on conflict do nothing")
            .params(eventId, consumer).update();
    }
}
