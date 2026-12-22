package dev.casebase.knowledge.domain.chunk.service;

import dev.casebase.knowledge.domain.supportcase.CaseRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class IndexingListener {

    private static final Logger log = LoggerFactory.getLogger(IndexingListener.class);

    private final IndexingService indexing;

    public IndexingListener(IndexingService indexing) {
        this.indexing = indexing;
    }

    @TransactionalEventListener
    void onCaseRegistered(CaseRegisteredEvent event) {
        try {
            indexing.indexCase(event.caseId());
        } catch (RuntimeException e) {
            log.warn("Case {} saved but not indexed", event.caseId(), e);
        }
    }
}
