package dev.casebase.knowledge.consumer;

import dev.casebase.events.CaseRegistered;
import dev.casebase.events.DocumentRegistered;
import dev.casebase.events.ReindexRequested;
import dev.casebase.events.RepoUpdated;
import dev.casebase.knowledge.domain.chunk.service.IndexingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class IndexingConsumer {

    private static final Logger log = LoggerFactory.getLogger(IndexingConsumer.class);
    private static final String CASES = "case-indexer";
    private static final String DOCUMENTS = "document-indexer";
    private static final String REPOS = "repo-indexer";

    private final IdempotentConsumer consumer;
    private final IndexingService indexing;

    public IndexingConsumer(IdempotentConsumer consumer, IndexingService indexing) {
        this.consumer = consumer;
        this.indexing = indexing;
    }

    @KafkaListener(id = CASES, topics = "casebase.case.registered.v1")
    void onCaseRegistered(String message) {
        consumer.consume(CASES, message, CaseRegistered.class, e -> indexing.indexCase(e.caseId()));
    }

    @KafkaListener(id = DOCUMENTS, topics = "casebase.document.registered.v1")
    void onDocumentRegistered(String message) {
        consumer.consume(DOCUMENTS, message, DocumentRegistered.class, e -> indexing.indexDocument(e.documentId()));
    }

    /** Own group: a full reindex does not delay cases that were just registered. */
    @KafkaListener(id = "case-reindexer", topics = "casebase.reindex.requested.v1", concurrency = "1")
    void onReindexRequested(String message) {
        consumer.consume("case-reindexer", message, ReindexRequested.class, e -> indexing.indexCase(e.sourceId()));
    }

    /** A whole repository may take many minutes, so this listener has a longer poll interval. */
    @KafkaListener(id = REPOS, topics = "casebase.repo.updated.v1", concurrency = "1",
        properties = "max.poll.interval.ms=3600000")
    void onRepoUpdated(String message) {
        consumer.consume(REPOS, message, RepoUpdated.class,
            e -> log.info("{}: {} files indexed", e.repo(), indexing.indexRepo(e.repo())));
    }
}
