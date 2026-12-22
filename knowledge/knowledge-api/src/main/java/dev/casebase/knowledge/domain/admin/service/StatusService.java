package dev.casebase.knowledge.domain.admin.service;

import dev.casebase.commons.redaction.RedactionProperties;
import dev.casebase.knowledge.domain.admin.dtos.StatusDto;
import dev.casebase.knowledge.domain.admin.repository.StatusRepository;
import dev.casebase.knowledge.infra.embedding.EmbeddingClient;
import dev.casebase.knowledge.infra.git.GitProperties;
import org.springframework.stereotype.Service;

@Service
public class StatusService {

    private final StatusRepository status;
    private final EmbeddingClient embeddings;
    private final GitProperties git;
    private final RedactionProperties redaction;

    public StatusService(StatusRepository status, EmbeddingClient embeddings, GitProperties git,
            RedactionProperties redaction) {
        this.status = status;
        this.embeddings = embeddings;
        this.git = git;
        this.redaction = redaction;
    }

    public StatusDto status() {
        String model = embeddings.enabled() ? embeddings.model() : null;
        return new StatusDto(status.count(model), model, git.hosts(),
            git.hasToken() ? git.host() : null, (int) redaction.terms().stream().filter(t -> !t.isBlank()).count());
    }
}
