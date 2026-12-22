package dev.casebase.knowledge.consumer;

import dev.casebase.events.RepoSyncRequested;
import dev.casebase.knowledge.domain.coderepository.service.RepositorySyncService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class RepositoryConsumer {

    private static final String REPOSITORIES = "repo-syncer";

    private final IdempotentConsumer consumer;
    private final RepositorySyncService repositories;

    public RepositoryConsumer(IdempotentConsumer consumer, RepositorySyncService repositories) {
        this.consumer = consumer;
        this.repositories = repositories;
    }

    /** One at a time, and with the same long poll interval as the other listener of repositories. */
    @KafkaListener(id = REPOSITORIES, topics = "casebase.repo.sync-requested.v1", concurrency = "1",
        properties = "max.poll.interval.ms=3600000")
    void onSyncRequested(String message) {
        consumer.consume(REPOSITORIES, message, RepoSyncRequested.class, e -> repositories.sync(e.repositoryId()));
    }
}
