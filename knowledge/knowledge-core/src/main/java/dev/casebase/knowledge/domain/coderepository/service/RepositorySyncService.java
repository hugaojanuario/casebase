package dev.casebase.knowledge.domain.coderepository.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import dev.casebase.codemap.SourceFile;
import dev.casebase.codemap.SymbolExtractor;
import dev.casebase.knowledge.domain.chunk.service.IndexingService;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto.CodeFileDto;
import dev.casebase.knowledge.domain.codefile.service.CodeFileService;
import dev.casebase.knowledge.domain.coderepository.CodeRepository;
import dev.casebase.knowledge.domain.coderepository.repository.CodeRepositoryRepository;
import dev.casebase.knowledge.domain.document.service.DocumentService;
import dev.casebase.knowledge.infra.git.GitClient;
import dev.casebase.knowledge.infra.text.TextDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/** Brings the last commit of a repository to the code map and to the documents. Git and embeddings run outside transactions. */
@Service
public class RepositorySyncService {

    private static final Logger log = LoggerFactory.getLogger(RepositorySyncService.class);
    private static final int BATCH = 100;
    private static final int MAX_FILE_BYTES = 1_000_000;
    private static final int MAX_PATH = 500;

    private final CodeRepositoryRepository repositories;
    private final CodeFileService files;
    private final DocumentService documents;
    private final IndexingService indexing;
    private final GitClient git;
    private final TransactionOperations transaction;
    private final SymbolExtractor extractor = new SymbolExtractor();

    public RepositorySyncService(CodeRepositoryRepository repositories, CodeFileService files, DocumentService documents,
            IndexingService indexing, GitClient git, TransactionOperations transaction) {
        this.repositories = repositories;
        this.files = files;
        this.documents = documents;
        this.indexing = indexing;
        this.git = git;
        this.transaction = transaction;
    }

    /** A failure is shown in the repository instead of being retried: most need someone to fix an address or a token. */
    public void sync(UUID id) {
        CodeRepository repository = repositories.findById(id).orElse(null);
        if (repository == null) {
            return;
        }
        update(id, CodeRepository::start);
        try {
            String head = git.head(repository.getUrl(), repository.getBranch());
            int codeFiles = repository.getCodeFiles();
            int docs = repository.getDocuments();
            if (!head.equals(repository.getCommitId())) {
                Reader reader = new Reader(repository.getName());
                git.read(repository.getUrl(), repository.getBranch(), reader::accepts, MAX_FILE_BYTES, reader::read);
                reader.finish();
                codeFiles = reader.code.size();
                docs = reader.documents.size();
            }
            indexing.indexRepo(repository.getName());
            int savedFiles = codeFiles;
            int savedDocuments = docs;
            update(id, r -> r.finish(head, savedFiles, savedDocuments));
            log.info("{}: {} code files and {} documents at {}", repository.getName(), codeFiles, docs, head);
        } catch (RuntimeException e) {
            log.warn("{} not synced", repository.getName(), e);
            update(id, r -> r.fail(e.getMessage() == null ? e.toString() : e.getMessage()));
        }
        if (!repositories.existsById(id)) {
            files.delete(repository.getName());
            documents.deleteRepo(repository.getName());
        }
    }

    private void update(UUID id, Consumer<CodeRepository> change) {
        transaction.executeWithoutResult(tx -> repositories.findById(id).ifPresent(change));
    }

    private final class Reader {

        private final String repo;
        private final Set<String> code = new HashSet<>();
        private final Set<String> documents = new HashSet<>();
        private final List<CodeFileDto> batch = new ArrayList<>();

        private Reader(String repo) {
            this.repo = repo;
        }

        private boolean accepts(String path) {
            return path.length() <= MAX_PATH && (extractor.accepts(path) || extractor.isDocument(path));
        }

        private void read(String path, byte[] bytes) {
            String text = TextDecoder.decode(bytes).replace("\0", "");
            if (extractor.accepts(path)) {
                SourceFile file = extractor.extract(path, text);
                code.add(path);
                batch.add(new CodeFileDto(path, file.language(), file.symbols(), file.summary(), text));
                if (batch.size() == BATCH) {
                    save();
                }
            } else if (!text.isBlank()) {
                documents.add(path);
                RepositorySyncService.this.documents.save(repo, path, text);
            }
        }

        private void save() {
            if (!batch.isEmpty()) {
                files.save(new CodeFileBatchDto(repo, List.copyOf(batch)));
                batch.clear();
            }
        }

        private void finish() {
            save();
            files.keepOnly(repo, code);
            RepositorySyncService.this.documents.keepOnly(repo, documents);
        }
    }
}
