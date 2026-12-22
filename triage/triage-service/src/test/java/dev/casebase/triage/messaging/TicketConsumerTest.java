package dev.casebase.triage.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import dev.casebase.events.EventCodec;
import dev.casebase.events.EventEnvelope;
import dev.casebase.events.EventType;
import dev.casebase.events.TicketOpened;
import dev.casebase.triage.FakeChatModel;
import dev.casebase.triage.IntegrationTest;
import dev.casebase.triage.domain.ticket.dtos.TicketRequestDto;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.ticket.service.TicketService;
import org.apache.kafka.clients.consumer.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;

@IntegrationTest
class TicketConsumerTest {

    @Autowired
    TicketService tickets;
    @Autowired
    KafkaTemplate<String, String> kafka;
    @Autowired
    ConsumerFactory<String, String> consumers;
    @Autowired
    EventCodec codec;
    @Autowired
    FakeChatModel model;
    @Autowired
    JdbcClient jdbc;

    @Test
    void aRepeatedEventIsAnnouncedAgainButTriagedOnce() {
        model.answer("{\"probableCause\":\"c\",\"suspectFiles\":[1],\"confidence\":0.5}");
        UUID id = tickets.save(new TicketRequestDto("Export fails", null, "K-1"), TicketSource.GITHUB).getId();
        String message = codec.write(EventEnvelope.of(new TicketOpened(id)));
        kafka.send(EventType.TICKET_OPENED.topic(), id.toString(), message);
        kafka.send(EventType.TICKET_OPENED.topic(), id.toString(), message);

        List<String> announced = new ArrayList<>();
        try (Consumer<String, String> consumer = consumers.createConsumer("test", "t")) {
            consumer.subscribe(List.of(EventType.TICKET_TRIAGED.topic()));
            await().atMost(Duration.ofSeconds(40)).until(() -> {
                consumer.poll(Duration.ofMillis(200)).forEach(r -> announced.add(r.key()));
                return Collections.frequency(announced, id.toString()) == 2;
            });
        }
        assertThat(jdbc.sql("select count(*) from triage.triages where ticket_id = ?").param(id).query(Integer.class)
            .single()).isEqualTo(1);
    }
}
