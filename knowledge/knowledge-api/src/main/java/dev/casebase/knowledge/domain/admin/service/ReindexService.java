package dev.casebase.knowledge.domain.admin.service;

import java.util.List;
import java.util.UUID;

import dev.casebase.events.DocumentRegistered;
import dev.casebase.events.ReindexRequested;
import dev.casebase.events.RepoUpdated;
import dev.casebase.knowledge.domain.codefile.repository.CodeFileRepository;
import dev.casebase.knowledge.domain.document.repository.DocumentRepository;
import dev.casebase.knowledge.domain.supportcase.repository.SupportCaseRepository;
import dev.casebase.knowledge.infra.messaging.OutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReindexService {

    private final SupportCaseRepository cases;
    private final CodeFileRepository files;
    private final DocumentRepository documents;
    private final OutboxRepository outbox;

    public ReindexService(SupportCaseRepository cases, CodeFileRepository files, DocumentRepository documents,
            OutboxRepository outbox) {
        this.cases = cases;
        this.files = files;
        this.documents = documents;
        this.outbox = outbox;
    }

    /** Used after changing the embedding model: one event per case, document and repository. */
    @Transactional
    public int reindexAll() {
        List<UUID> caseIds = cases.findAllIds();
        List<UUID> documentIds = documents.findAllIds();
        List<String> repos = files.findRepos();
        caseIds.forEach(id -> outbox.append("case", new ReindexRequested(id)));
        documentIds.forEach(id -> outbox.append("document", new DocumentRegistered(id)));
        repos.forEach(repo -> outbox.append("repo", new RepoUpdated(repo)));
        return caseIds.size() + documentIds.size() + repos.size();
    }
}
