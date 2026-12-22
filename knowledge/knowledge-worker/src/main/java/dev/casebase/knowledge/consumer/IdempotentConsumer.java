package dev.casebase.knowledge.consumer;

import java.util.function.Consumer;

import dev.casebase.events.EventCodec;
import dev.casebase.events.EventEnvelope;
import dev.casebase.events.EventPayload;
import dev.casebase.knowledge.infra.messaging.ProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * The event is marked after the work, not before: a crash in the middle repeats the work, which replaces the same rows,
 * instead of losing it.
 */
@Component
public class IdempotentConsumer {

    private static final Logger log = LoggerFactory.getLogger(IdempotentConsumer.class);

    private final EventCodec codec;
    private final ProcessedEventRepository processed;

    public IdempotentConsumer(EventCodec codec, ProcessedEventRepository processed) {
        this.codec = codec;
        this.processed = processed;
    }

    public <T extends EventPayload> void consume(String consumer, String message, Class<T> type, Consumer<T> work) {
        EventEnvelope<T> event = codec.read(message, type);
        if (processed.exists(event.eventId(), consumer)) {
            log.info("Event {} already processed by {}", event.eventId(), consumer);
            return;
        }
        work.accept(event.payload());
        processed.save(event.eventId(), consumer);
    }
}
