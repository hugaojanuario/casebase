package dev.casebase.triage.domain.triage;

import java.util.UUID;

public record SimilarCase(UUID id, String externalRef, String title, double score) {
}
