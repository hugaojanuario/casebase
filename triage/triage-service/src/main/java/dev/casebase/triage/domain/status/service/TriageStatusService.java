package dev.casebase.triage.domain.status.service;

import java.util.List;

import dev.casebase.triage.domain.status.dtos.TriageStatusDto;
import dev.casebase.triage.infra.github.GithubProperties;
import dev.casebase.triage.infra.llm.LlmClient;
import org.springframework.stereotype.Service;

@Service
public class TriageStatusService {

    private final LlmClient llm;
    private final GithubProperties github;

    public TriageStatusService(LlmClient llm, GithubProperties github) {
        this.llm = llm;
        this.github = github;
    }

    public TriageStatusDto status() {
        return new TriageStatusDto(llm.enabled() ? llm.model() : null,
            github.webhookSecret().isBlank() ? List.of() : github.repos());
    }
}
