package dev.casebase.knowledge.domain.admin.service;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import dev.casebase.events.EventType;
import dev.casebase.knowledge.infra.exception.BusinessRuleException;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class DlqService {

    private static final String GROUP = "casebase-dlq-reprocess";

    private final ConsumerFactory<String, String> consumers;
    private final KafkaTemplate<String, String> kafka;

    public DlqService(ConsumerFactory<String, String> consumers, KafkaTemplate<String, String> kafka) {
        this.consumers = consumers;
        this.kafka = kafka;
    }

    /**
     * Sends back to the original topic what was in the DLQ when the call started. Stopping there matters: an event that
     * fails again returns to the DLQ and would loop forever.
     */
    public synchronized int reprocess(String type) {
        EventType event;
        try {
            event = EventType.from(type);
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException(e.getMessage());
        }
        int sent = 0;
        try (Consumer<String, String> consumer = consumers.createConsumer(GROUP, "admin")) {
            List<TopicPartition> partitions = consumer.partitionsFor(event.dlq()).stream()
                .map(p -> new TopicPartition(p.topic(), p.partition())).toList();
            consumer.assign(partitions);
            Map<TopicPartition, Long> end = consumer.endOffsets(partitions);
            while (partitions.stream().anyMatch(p -> consumer.position(p) < end.get(p))) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(1));
                for (ConsumerRecord<String, String> r : records) {
                    if (r.offset() < end.get(new TopicPartition(r.topic(), r.partition()))) {
                        kafka.send(event.topic(), r.key(), r.value()).join();
                        sent++;
                    }
                }
            }
            end.forEach(consumer::seek);
            consumer.commitSync();
        }
        return sent;
    }
}
