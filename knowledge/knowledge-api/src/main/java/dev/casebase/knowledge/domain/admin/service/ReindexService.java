package dev.casebase.knowledge.domain.admin.service;

import java.util.List;
import java.util.UUID;

import dev.casebase.events.ReindexRequested;
import dev.casebase.events.RepoUpdated;
import dev.casebase.knowledge.domain.codefile.repository.CodeFileRepository;
import dev.casebase.knowledge.domain.supportcase.repository.SupportCaseRepository;
import dev.casebase.knowledge.infra.messaging.OutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReindexService {

    private final SupportCaseRepository cases;
    private final CodeFileRepository files;
    private final OutboxRepository outbox;

    public ReindexService(SupportCaseRepository cases, CodeFileRepository files, OutboxRepository outbox) {
        this.cases = cases;
        this.files = files;
        this.outbox = outbox;
    }

    /** Used after changing the embedding model: one event per case and one per repository. */
    @Transactional
    public int reindexAll() {
        List<UUID> caseIds = cases.findAllIds();
        List<String> repos = files.findRepos();
        caseIds.forEach(id -> outbox.append("case", new ReindexRequested(id)));
        repos.forEach(repo -> outbox.append("repo", new RepoUpdated(repo)));
        return caseIds.size() + repos.size();
    }
}
