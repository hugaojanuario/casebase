package dev.casebase.knowledge.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import dev.casebase.events.EventType;
import dev.casebase.knowledge.IntegrationTest;
import dev.casebase.knowledge.KafkaTestConfiguration;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.CaseSource;
import dev.casebase.knowledge.domain.supportcase.service.SupportCaseService;
import dev.casebase.knowledge.infra.messaging.OutboxRepository;
import org.apache.kafka.clients.consumer.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/** The scheduler is off: each test decides when the publisher runs, to prove what happens in between. */
@IntegrationTest
@Import(KafkaTestConfiguration.class)
@TestPropertySource(properties = "spring.kafka.admin.auto-create=true")
class OutboxPublisherTest {

    @Autowired
    SupportCaseService cases;
    @Autowired
    OutboxRepository outbox;
    @Autowired
    KafkaTemplate<String, String> kafka;
    @Autowired
    ConsumerFactory<String, String> consumers;
    @Autowired
    TransactionTemplate transaction;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    MockMvc mvc;

    @BeforeEach
    void emptyOutbox() {
        jdbc.sql("delete from outbox").update();
    }

    SupportCase register() {
        return cases.register(new CaseRequestDto("O-" + UUID.randomUUID(), null, null, List.of(), List.of(), null, "t",
            "s", null, "x", List.of(), List.of(), null), CaseSource.MANUAL);
    }

    int pending() {
        return jdbc.sql("select count(*) from outbox where published_at is null").query(Integer.class).single();
    }

    List<String> read(String topic, String mustContain) {
        List<String> found = new ArrayList<>();
        try (Consumer<String, String> consumer = consumers.createConsumer("test-" + UUID.randomUUID(), "t")) {
            consumer.subscribe(List.of(topic));
            long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
            while (found.isEmpty() && System.nanoTime() < deadline) {
                consumer.poll(Duration.ofMillis(300)).forEach(r -> {
                    if (r.value().contains(mustContain)) {
                        found.add(r.value());
                    }
                });
            }
        }
        return found;
    }

    @Test
    void aCrashBetweenCommitAndSendDoesNotLoseTheEvent() {
        SupportCase c = register();
        assertThat(pending()).isEqualTo(1);

        new OutboxPublisher(outbox, brokenKafka(), transaction).publishPending();
        assertThat(pending()).isEqualTo(1);

        new OutboxPublisher(outbox, kafka, transaction).publishPending();
        assertThat(pending()).isZero();
        assertThat(read(EventType.CASE_REGISTERED.topic(), c.getId().toString())).hasSize(1);
    }

    @Test
    void aRolledBackCaseAnnouncesNothing() {
        transaction.executeWithoutResult(tx -> {
            register();
            tx.setRollbackOnly();
        });
        assertThat(pending()).isZero();
    }

    @Test
    void reindexAsksForEverything() throws Exception {
        register();
        jdbc.sql("delete from outbox").update();
        int total = jdbc.sql("select count(*) from cases").query(Integer.class).single()
            + jdbc.sql("select count(*) from documents").query(Integer.class).single()
            + jdbc.sql("select count(distinct repo) from code_files").query(Integer.class).single();
        mvc.perform(post("/admin/reindex")).andExpect(status().isAccepted()).andExpect(jsonPath("$.events").value(total));
        assertThat(pending()).isEqualTo(total);
    }

    @Test
    void sendsDeadLettersBackOnce() throws Exception {
        String marker = UUID.randomUUID().toString();
        kafka.send(EventType.TICKET_TRIAGED.dlq(), "k", marker).join();

        mvc.perform(post("/admin/dlq/ticket.triaged/reprocess")).andExpect(jsonPath("$.events").value(1));
        mvc.perform(post("/admin/dlq/ticket.triaged/reprocess")).andExpect(jsonPath("$.events").value(0));
        assertThat(read(EventType.TICKET_TRIAGED.topic(), marker)).hasSize(1);
        mvc.perform(post("/admin/dlq/nope/reprocess")).andExpect(status().isUnprocessableContent());
    }

    @SuppressWarnings("unchecked")
    static KafkaTemplate<String, String> brokenKafka() {
        KafkaTemplate<String, String> broken = mock(KafkaTemplate.class);
        when(broken.send(any(), any(), any())).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));
        return broken;
    }
}
