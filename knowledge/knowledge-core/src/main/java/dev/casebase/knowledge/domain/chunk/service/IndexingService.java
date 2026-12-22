package dev.casebase.knowledge.domain.chunk.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.chunk.ChunkDraft;
import dev.casebase.knowledge.domain.chunk.enums.SourceType;
import dev.casebase.knowledge.domain.chunk.repository.ChunkRepository;
import dev.casebase.knowledge.domain.codefile.CodeFile;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.repository.SupportCaseRepository;
import dev.casebase.knowledge.infra.embedding.EmbeddingClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** Embeddings are computed outside the transaction, so a slow model never holds a database connection. */
@Service
public class IndexingService {

    private final SupportCaseRepository cases;
    private final ChunkRepository chunks;
    private final CaseChunker chunker;
    private final EmbeddingClient embeddings;
    private final TransactionTemplate transaction;

    public IndexingService(SupportCaseRepository cases, ChunkRepository chunks, CaseChunker chunker,
            EmbeddingClient embeddings, PlatformTransactionManager transactionManager) {
        this.cases = cases;
        this.chunks = chunks;
        this.chunker = chunker;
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
            chunks.delete(SourceType.CASE, List.of(caseId));
            chunks.insert(SourceType.CASE, drafts, vectors, embeddings.model());
            cases.markIndexed(caseId, seen);
        });
    }

    public void indexCodeFiles(List<CodeFile> files) {
        List<ChunkDraft> drafts = files.stream().map(CodeFile::toChunk).toList();
        List<float[]> vectors = embed(drafts);
        transaction.executeWithoutResult(tx -> {
            chunks.delete(SourceType.CODE_FILE, files.stream().map(CodeFile::getId).toList());
            chunks.insert(SourceType.CODE_FILE, drafts, vectors, embeddings.model());
        });
    }

    private List<float[]> embed(List<ChunkDraft> drafts) {
        return embeddings.enabled() ? embeddings.embed(drafts.stream().map(ChunkDraft::content).toList()) : null;
    }
}
