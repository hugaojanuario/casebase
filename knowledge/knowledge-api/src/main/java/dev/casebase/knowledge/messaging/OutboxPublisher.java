package dev.casebase.knowledge.messaging;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import dev.casebase.events.EventType;
import dev.casebase.knowledge.infra.messaging.OutboxRepository;
import dev.casebase.knowledge.infra.messaging.OutboxRepository.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Rows are marked only after Kafka confirms them. A crash in between sends the event again, and consumers ignore the
 * repeated one.
 */
@Component
@ConditionalOnProperty(name = "casebase.outbox.enabled", matchIfMissing = true)
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final int BATCH = 200;
    private static final int KEEP_DAYS = 7;

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionOperations transaction;

    public OutboxPublisher(OutboxRepository outbox, KafkaTemplate<String, String> kafka,
            TransactionOperations transaction) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.transaction = transaction;
    }

    @Scheduled(fixedDelayString = "${casebase.outbox.interval}")
    public void publishPending() {
        try {
            while (transaction.execute(tx -> publishBatch()) == BATCH) {
                log.debug("Outbox still has pending events");
            }
        } catch (RuntimeException e) {
            log.warn("Outbox not published, trying again soon: {}", e.getMessage());
        }
    }

    @Scheduled(cron = "0 0 3 * * *")
    void purge() {
        log.info("{} old events removed from the outbox", outbox.purge(KEEP_DAYS));
    }

    private int publishBatch() {
        List<Message> messages = outbox.lockPending(BATCH);
        if (messages.isEmpty()) {
            return 0;
        }
        CompletableFuture<?>[] sent = messages.stream()
            .map(m -> kafka.send(EventType.from(m.eventType()).topic(), m.key(), m.body()))
            .toArray(CompletableFuture[]::new);
        try {
            CompletableFuture.allOf(sent).get(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Kafka did not confirm the batch", e);
        }
        outbox.markPublished(messages.stream().map(Message::id).toList());
        return messages.size();
    }
}
