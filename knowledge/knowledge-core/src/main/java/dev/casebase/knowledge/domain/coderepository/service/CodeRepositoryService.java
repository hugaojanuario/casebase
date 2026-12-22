package dev.casebase.knowledge.domain.coderepository.service;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.commons.exception.ConflictException;
import dev.casebase.commons.exception.NotFoundException;
import dev.casebase.events.RepoSyncRequested;
import dev.casebase.knowledge.domain.codefile.service.CodeFileService;
import dev.casebase.knowledge.domain.coderepository.CodeRepository;
import dev.casebase.knowledge.domain.coderepository.dtos.CodeRepositoryRequestDto;
import dev.casebase.knowledge.domain.coderepository.enums.SyncStatus;
import dev.casebase.knowledge.domain.coderepository.repository.CodeRepositoryRepository;
import dev.casebase.knowledge.domain.document.service.DocumentService;
import dev.casebase.knowledge.infra.git.GitProperties;
import dev.casebase.knowledge.infra.messaging.OutboxRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CodeRepositoryService {

    private static final Pattern PATH = Pattern.compile("/[\\w.~-]+(?:/[\\w.~-]+)+");
    private static final int MAX_NAME = 200;

    private final CodeRepositoryRepository repositories;
    private final CodeFileService files;
    private final DocumentService documents;
    private final GitProperties git;
    private final OutboxRepository outbox;

    public CodeRepositoryService(CodeRepositoryRepository repositories, CodeFileService files, DocumentService documents,
            GitProperties git, OutboxRepository outbox) {
        this.repositories = repositories;
        this.files = files;
        this.documents = documents;
        this.git = git;
        this.outbox = outbox;
    }

    @Transactional(readOnly = true)
    public Page<CodeRepository> list(Pageable pageable) {
        return repositories.findAll(pageable);
    }

    @Transactional
    public CodeRepository add(CodeRepositoryRequestDto dto) {
        URI url = parse(dto.url());
        String path = url.getPath().replaceFirst("/$", "").replaceFirst("\\.git$", "");
        String name = path.substring(1);
        if (name.length() > MAX_NAME) {
            throw new BusinessRuleException("The name of the repository is too long.");
        }
        if (repositories.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Repository already registered: " + name);
        }
        String branch = dto.branch() == null || dto.branch().isBlank() ? null : dto.branch().strip();
        CodeRepository saved = repositories.saveAndFlush(new CodeRepository(name,
            "https://" + url.getHost().toLowerCase(Locale.ROOT) + path + ".git", branch));
        outbox.append("repository", new RepoSyncRequested(saved.getId()));
        return saved;
    }

    @Transactional
    public CodeRepository sync(UUID id) {
        CodeRepository repository = get(id);
        repository.queue();
        outbox.append("repository", new RepoSyncRequested(id));
        return repository;
    }

    /** Repositories already waiting or running are left alone. */
    @Transactional
    public int syncAll() {
        List<CodeRepository> idle = repositories.findByStatusIn(List.of(SyncStatus.READY, SyncStatus.FAILED));
        idle.forEach(r -> sync(r.getId()));
        return idle.size();
    }

    @Transactional
    public void remove(UUID id) {
        CodeRepository repository = get(id);
        files.delete(repository.getName());
        documents.deleteRepo(repository.getName());
        repositories.delete(repository);
    }

    private CodeRepository get(UUID id) {
        return repositories.findById(id).orElseThrow(() -> new NotFoundException("Repository", id));
    }

    /** Only HTTPS to known hosts: the server must not be used to reach other addresses of its network. */
    private URI parse(String text) {
        URI url;
        try {
            url = URI.create(text.strip());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("Invalid repository URL.");
        }
        if (!"https".equalsIgnoreCase(url.getScheme()) || url.getHost() == null || url.getPort() != -1
                || url.getRawUserInfo() != null || url.getRawQuery() != null || url.getRawFragment() != null
                || !PATH.matcher(url.getRawPath().replaceFirst("/$", "")).matches() || url.getRawPath().contains("..")) {
            throw new BusinessRuleException("Use the HTTPS address of the repository, like https://github.com/owner/name, "
                + "without user or password.");
        }
        if (!git.allows(url.getHost())) {
            throw new BusinessRuleException("Host not allowed: " + url.getHost() + ". Allowed: "
                + String.join(", ", git.hosts()) + ". The server sets them in GIT_ALLOWED_HOSTS.");
        }
        return url;
    }
}
