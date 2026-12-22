package dev.casebase.triage.infra.knowledge;

import java.util.List;
import java.util.UUID;

public record CaseDetail(UUID id, String title, String symptom, String rootCause, String solution,
        List<String> filesChanged) {
}
