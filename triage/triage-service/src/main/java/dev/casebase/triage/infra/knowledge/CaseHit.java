package dev.casebase.triage.infra.knowledge;

import java.util.List;
import java.util.UUID;

public record CaseHit(UUID id, String externalRef, String title, List<String> stack, String summary,
        List<String> filesChanged, double score) {
}
