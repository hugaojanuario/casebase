package dev.casebase.importer.messaging;

import dev.casebase.events.EventCodec;
import dev.casebase.events.EventEnvelope;
import dev.casebase.events.EventPayload;
import dev.casebase.events.EventType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class EventPublisher {

    private final KafkaTemplate<String, String> kafka;
    private final EventCodec codec;

    public EventPublisher(KafkaTemplate<String, String> kafka, JsonMapper json) {
        this.kafka = kafka;
        this.codec = new EventCodec(json);
    }

    public void publish(EventPayload payload) {
        kafka.send(EventType.of(payload).topic(), payload.key(), codec.write(EventEnvelope.of(payload))).join();
    }
}
