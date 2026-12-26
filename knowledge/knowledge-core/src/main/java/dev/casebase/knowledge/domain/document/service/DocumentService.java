package dev.casebase.knowledge.domain.document.service;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.commons.exception.NotFoundException;
import dev.casebase.commons.redaction.Redactor;
import dev.casebase.commons.security.CallerContext;
import dev.casebase.events.DocumentRegistered;
import dev.casebase.knowledge.domain.chunk.enums.SourceType;
import dev.casebase.knowledge.domain.chunk.repository.ChunkRepository;
import dev.casebase.knowledge.domain.document.Document;
import dev.casebase.knowledge.domain.document.repository.DocumentPath;
import dev.casebase.knowledge.domain.document.repository.DocumentRepository;
import dev.casebase.knowledge.infra.messaging.OutboxRepository;
import dev.casebase.knowledge.infra.text.Headings;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentService {

    private static final int MAX_PATH = 500;
    private static final int MAX_TITLE = 500;
    private static final Pattern HEADING = Pattern.compile("(?m)^#{1,2}[ \\t]++(.+)$");

    private final DocumentRepository documents;
    private final ChunkRepository chunks;
    private final Redactor redactor;
    private final OutboxRepository outbox;

    public DocumentService(DocumentRepository documents, ChunkRepository chunks, Redactor redactor,
            OutboxRepository outbox) {
        this.documents = documents;
        this.chunks = chunks;
        this.redactor = redactor;
        this.outbox = outbox;
    }

    @Transactional(readOnly = true)
    public Page<Document> list(Pageable pageable) {
        return documents.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Document get(UUID id) {
        return documents.findById(id).orElseThrow(() -> new NotFoundException("Document", id));
    }

    @Transactional
    public Document register(String path, String markdown) {
        return save(null, path, markdown);
    }

    /** The path identifies the document: saving it again replaces the content, and equal content changes nothing. */
    @Transactional
    public Document save(String repo, String path, String markdown) {
        if (markdown == null || markdown.isBlank()) {
            throw new BusinessRuleException("Document is empty.");
        }
        String cleanPath = path == null ? "" : redactor.redact(path.strip());
        if (cleanPath.isEmpty() || cleanPath.length() > MAX_PATH) {
            throw new BusinessRuleException("The document needs a path of up to " + MAX_PATH + " characters.");
        }
        String content = redactor.redact(markdown.replace("\0", "").replace("\uFEFF", "").replace("\r\n", "\n").strip());
        Document d = documents.find(repo, cleanPath).orElseGet(() -> new Document(repo, cleanPath));
        if (content.equals(d.getContent())) {
            return d;
        }
        d.write(title(content, cleanPath), content, CallerContext.name());
        Document saved = documents.saveAndFlush(d);
        outbox.append("document", new DocumentRegistered(saved.getId()));
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        delete(List.of(get(id).getId()));
    }

    @Transactional
    public void delete(List<UUID> ids) {
        chunks.delete(SourceType.DOCUMENT, ids);
        documents.deleteAllByIdInBatch(ids);
    }

    @Transactional
    public void deleteRepo(String repo) {
        delete(documents.findIds(repo));
    }

    /** Removes what no longer exists in the repository. */
    @Transactional
    public void keepOnly(String repo, Set<String> paths) {
        Set<String> kept = paths.stream().map(redactor::redact).collect(Collectors.toSet());
        delete(documents.findPaths(repo).stream().filter(d -> !kept.contains(d.getPath())).map(DocumentPath::getId).toList());
    }

    private static String title(String content, String path) {
        Matcher heading = HEADING.matcher(content);
        String title = heading.find() ? Headings.text(heading.group(1)) : path.substring(path.lastIndexOf('/') + 1);
        return title.length() > MAX_TITLE ? title.substring(0, MAX_TITLE) : title;
    }
}
