package dev.casebase.knowledge.domain.chunk.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.chunk.ChunkDraft;
import dev.casebase.knowledge.domain.chunk.enums.SourceType;
import dev.casebase.knowledge.domain.chunk.repository.ChunkRepository;
import dev.casebase.knowledge.domain.codefile.CodeFile;
import dev.casebase.knowledge.domain.codefile.repository.CodeFileRepository;
import dev.casebase.knowledge.domain.document.Document;
import dev.casebase.knowledge.domain.document.repository.DocumentRepository;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.repository.SupportCaseRepository;
import dev.casebase.knowledge.infra.embedding.EmbeddingClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Embeddings are computed outside the transaction, so a slow model never holds a database connection. Code and documents
 * are saved as text first and can be found by their words while the vectors are not ready.
 */
@Service
public class IndexingService {

    private static final int TEXT_BATCH = 500;
    private static final int VECTOR_BATCH = 64;

    private final SupportCaseRepository cases;
    private final CodeFileRepository files;
    private final ChunkRepository chunks;
    private final DocumentRepository documents;
    private final CaseChunker chunker;
    private final DocumentChunker documentChunker;
    private final EmbeddingClient embeddings;
    private final TransactionTemplate transaction;

    public IndexingService(SupportCaseRepository cases, CodeFileRepository files, DocumentRepository documents,
            ChunkRepository chunks, CaseChunker chunker, DocumentChunker documentChunker, EmbeddingClient embeddings,
            PlatformTransactionManager transactionManager) {
        this.cases = cases;
        this.files = files;
        this.chunks = chunks;
        this.documents = documents;
        this.chunker = chunker;
        this.documentChunker = documentChunker;
        this.embeddings = embeddings;
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void indexCase(UUID caseId) {
        SupportCase c = transaction.execute(tx -> cases.findById(caseId).orElse(null));
        if (c == null) {
            return;
        }
        List<ChunkDraft> drafts = chunker.chunk(c);
        List<float[]> vectors = embed(drafts);
        OffsetDateTime seen = c.getUpdatedAt();
        transaction.executeWithoutResult(tx -> {
            if (cases.markIndexed(caseId, seen) == 1) {
                chunks.delete(SourceType.CASE, List.of(caseId));
                chunks.insert(SourceType.CASE, drafts, vectors, embeddings.model());
            }
        });
    }

    /** A document edited meanwhile is skipped, because the newer version has its own event. */
    public void indexDocument(UUID documentId) {
        Document d = transaction.execute(tx -> documents.findById(documentId).orElse(null));
        if (d == null) {
            return;
        }
        List<ChunkDraft> drafts = documentChunker.chunk(d);
        replaceDocument(d, drafts, null);
        if (embeddings.enabled()) {
            replaceDocument(d, drafts, embed(drafts));
        }
    }

    private void replaceDocument(Document d, List<ChunkDraft> drafts, List<float[]> vectors) {
        transaction.executeWithoutResult(tx -> {
            if (documents.existsByIdAndUpdatedAt(d.getId(), d.getUpdatedAt())) {
                chunks.delete(SourceType.DOCUMENT, List.of(d.getId()));
                chunks.insert(SourceType.DOCUMENT, drafts, vectors, embeddings.model());
            }
        });
    }

    public int indexRepo(String repo) {
        List<CodeFile> batch;
        while (!(batch = files.findUnsearchable(repo, TEXT_BATCH)).isEmpty()) {
            replaceCodeFiles(batch, chunksOf(batch), null);
        }
        int indexed = 0;
        while (!(batch = files.findOutdated(repo, embeddings.model(), VECTOR_BATCH)).isEmpty()) {
            List<ChunkDraft> drafts = chunksOf(batch);
            replaceCodeFiles(batch, drafts, embed(drafts));
            indexed += batch.size();
        }
        return indexed;
    }

    private static List<ChunkDraft> chunksOf(List<CodeFile> files) {
        return files.stream().map(CodeFile::toChunk).toList();
    }

    private void replaceCodeFiles(List<CodeFile> files, List<ChunkDraft> drafts, List<float[]> vectors) {
        transaction.executeWithoutResult(tx -> {
            chunks.delete(SourceType.CODE_FILE, files.stream().map(CodeFile::getId).toList());
            chunks.insert(SourceType.CODE_FILE, drafts, vectors, embeddings.model());
        });
    }

    private List<float[]> embed(List<ChunkDraft> drafts) {
        return embeddings.enabled() ? embeddings.embed(drafts.stream().map(ChunkDraft::content).toList()) : null;
    }
}
