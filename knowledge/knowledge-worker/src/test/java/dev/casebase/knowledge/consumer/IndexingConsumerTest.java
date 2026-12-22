package dev.casebase.knowledge.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import dev.casebase.events.CaseRegistered;
import dev.casebase.events.DocumentRegistered;
import dev.casebase.events.EventCodec;
import dev.casebase.events.EventEnvelope;
import dev.casebase.events.EventType;
import dev.casebase.events.RepoUpdated;
import dev.casebase.knowledge.FakeEmbeddingClient;
import dev.casebase.knowledge.KafkaTestConfiguration;
import dev.casebase.knowledge.KnowledgeTestConfiguration;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto.CodeFileDto;
import dev.casebase.knowledge.domain.codefile.service.CodeFileService;
import dev.casebase.knowledge.domain.document.service.DocumentService;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.CaseSource;
import dev.casebase.knowledge.domain.supportcase.enums.CaseStatus;
import dev.casebase.knowledge.domain.supportcase.service.SupportCaseService;
import org.apache.kafka.clients.consumer.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootTest(properties = {"spring.flyway.enabled=true", "casebase.cache.enabled=false",
    "spring.ai.model.embedding=none",
    "casebase.storage.path=target/test-storage", "casebase.consumer.retry.attempts=2",
    "casebase.consumer.retry.initial-interval=50ms"})
@Import({KnowledgeTestConfiguration.class, KafkaTestConfiguration.class})
class IndexingConsumerTest {

    @Autowired
    SupportCaseService cases;
    @Autowired
    CodeFileService files;
    @Autowired
    DocumentService documents;
    @Autowired
    KafkaTemplate<String, String> kafka;
    @Autowired
    ConsumerFactory<String, String> consumers;
    @Autowired
    EventCodec codec;
    @Autowired
    FakeEmbeddingClient embeddings;
    @Autowired
    JdbcClient jdbc;

    @AfterEach
    void restore() {
        embeddings.down(false);
    }

    UUID register() {
        return cases.register(new CaseRequestDto("W-" + UUID.randomUUID(), null, null, List.of(), List.of(), null, "t",
            "symptom", null, "solution", List.of(), List.of(), null), CaseSource.MANUAL).getId();
    }

    String send(UUID caseId) {
        String message = codec.write(EventEnvelope.of(new CaseRegistered(caseId)));
        kafka.send(EventType.CASE_REGISTERED.topic(), caseId.toString(), message).join();
        return message;
    }

    void awaitIndexed(UUID caseId) {
        await().atMost(Duration.ofSeconds(30))
            .untilAsserted(() -> assertThat(cases.get(caseId).getStatus()).isEqualTo(CaseStatus.INDEXED));
    }

    List<UUID> chunkIds(UUID sourceId) {
        return jdbc.sql("select id from chunks where source_id = ? order by id").param(sourceId).query(UUID.class).list();
    }

    @Test
    void aRepeatedEventIndexesOnlyOnce() {
        UUID id = register();
        String message = send(id);
        awaitIndexed(id);
        List<UUID> chunks = chunkIds(id);
        assertThat(chunks).hasSize(2);

        kafka.send(EventType.CASE_REGISTERED.topic(), id.toString(), message).join();
        UUID other = register();
        kafka.send(EventType.CASE_REGISTERED.topic(), id.toString(),
            codec.write(EventEnvelope.of(new CaseRegistered(other)))).join();
        awaitIndexed(other);

        assertThat(chunkIds(id)).isEqualTo(chunks);
    }

    @Test
    void afterTheRetriesTheEventGoesToTheDlq() {
        embeddings.down(true);
        UUID id = register();
        String message = send(id);

        assertThat(dlq(message)).isTrue();
        assertThat(cases.get(id).getStatus()).isEqualTo(CaseStatus.REGISTERED);

        embeddings.down(false);
        kafka.send(EventType.CASE_REGISTERED.topic(), id.toString(), message).join();
        awaitIndexed(id);
    }

    @Test
    void anUnreadableMessageDoesNotBlockTheTopic() {
        kafka.send(EventType.CASE_REGISTERED.topic(), "x", "not json").join();
        UUID id = register();
        kafka.send(EventType.CASE_REGISTERED.topic(), "x", codec.write(EventEnvelope.of(new CaseRegistered(id)))).join();

        awaitIndexed(id);
        assertThat(dlq("not json")).isTrue();
    }

    @Test
    void indexesADocument() {
        UUID id = documents.register("a.md", "# A\n\ntext").getId();
        kafka.send(EventType.DOCUMENT_REGISTERED.topic(), id.toString(),
            codec.write(EventEnvelope.of(new DocumentRegistered(id)))).join();
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(chunkIds(id)).hasSize(1));
    }

    @Test
    void indexesARepository() {
        files.save(new CodeFileBatchDto("acme/worker", List.of(new CodeFileDto("a/B.java", "java", List.of("B"), null, null))));
        kafka.send(EventType.REPO_UPDATED.topic(), "acme/worker",
            codec.write(EventEnvelope.of(new RepoUpdated("acme/worker")))).join();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(
            jdbc.sql("select count(*) from chunks where metadata ->> 'repo' = 'acme/worker'").query(Integer.class).single())
            .isEqualTo(1));
    }

    boolean dlq(String message) {
        try (Consumer<String, String> consumer = consumers.createConsumer("dlq-" + UUID.randomUUID(), "t")) {
            consumer.subscribe(List.of(EventType.CASE_REGISTERED.dlq()));
            for (int i = 0; i < 60; i++) {
                for (var r : consumer.poll(Duration.ofMillis(300))) {
                    if (r.value().equals(message)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
