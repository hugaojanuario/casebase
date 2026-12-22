package dev.casebase.knowledge.infra.messaging;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import dev.casebase.events.EventCodec;
import dev.casebase.events.EventEnvelope;
import dev.casebase.events.EventPayload;
import dev.casebase.events.EventType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class OutboxRepository {

    private final JdbcClient jdbc;
    private final EventCodec codec;

    public OutboxRepository(JdbcClient jdbc, EventCodec codec) {
        this.jdbc = jdbc;
        this.codec = codec;
    }

    public record Message(UUID id, String key, String eventType, String body) {
    }

    /** Joins the transaction of the change it announces: both are saved or none is. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void append(String aggregateType, EventPayload payload) {
        EventEnvelope<EventPayload> event = EventEnvelope.of(payload);
        jdbc.sql("""
            insert into outbox (id, aggregate_type, aggregate_id, event_type, payload)
            values (?, ?, ?, ?, cast(? as jsonb))
            """)
            .params(event.eventId(), aggregateType, payload.key(), EventType.of(payload).value(), codec.write(event))
            .update();
    }

    /** SKIP LOCKED lets several instances publish at the same time without sending the same row. */
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Message> lockPending(int limit) {
        return jdbc.sql("""
            select id, aggregate_id, event_type, payload from outbox
            where published_at is null order by position limit ? for update skip locked
            """)
            .param(limit)
            .query((rs, i) -> new Message(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getString(4)))
            .list();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void markPublished(Collection<UUID> ids) {
        jdbc.sql("update outbox set published_at = now() where id = any (?)").param(ids.toArray(UUID[]::new)).update();
    }

    @Transactional
    public int purge(int days) {
        return jdbc.sql("delete from outbox where published_at < now() - make_interval(days => ?)").param(days).update();
    }
}
