package dev.casebase.triage.messaging;

import java.util.UUID;

import dev.casebase.events.EventCodec;
import dev.casebase.events.EventEnvelope;
import dev.casebase.events.EventPayload;
import dev.casebase.events.EventType;
import dev.casebase.events.TicketOpened;
import dev.casebase.events.TicketTriaged;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Waits for the broker, so a failure reaches the caller, which sends again: GitHub or the Kafka retry. */
@Component
public class TicketPublisher {

    private final EventCodec codec;
    private final KafkaTemplate<String, String> kafka;

    public TicketPublisher(EventCodec codec, KafkaTemplate<String, String> kafka) {
        this.codec = codec;
        this.kafka = kafka;
    }

    public void opened(UUID ticketId) {
        send(new TicketOpened(ticketId));
    }

    void triaged(UUID ticketId) {
        send(new TicketTriaged(ticketId));
    }

    private void send(EventPayload event) {
        kafka.send(EventType.of(event).topic(), event.key(), codec.write(EventEnvelope.of(event))).join();
    }
}
