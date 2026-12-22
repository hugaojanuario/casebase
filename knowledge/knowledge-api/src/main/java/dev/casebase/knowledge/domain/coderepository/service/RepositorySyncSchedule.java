package dev.casebase.knowledge.domain.coderepository.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Cheap to run often: a repository without new commits is not downloaded again. */
@Component
public class RepositorySyncSchedule {

    private static final Logger log = LoggerFactory.getLogger(RepositorySyncSchedule.class);

    private final CodeRepositoryService repositories;

    public RepositorySyncSchedule(CodeRepositoryService repositories) {
        this.repositories = repositories;
    }

    @Scheduled(cron = "${casebase.git.sync-cron}")
    void syncAll() {
        log.info("{} repositories queued for update", repositories.syncAll());
    }
}
