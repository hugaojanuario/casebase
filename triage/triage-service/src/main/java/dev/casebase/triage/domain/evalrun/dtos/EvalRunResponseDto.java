package dev.casebase.triage.domain.evalrun.dtos;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import dev.casebase.triage.domain.evalrun.EvalRun;

public record EvalRunResponseDto(UUID id, String datasetVersion, Map<String, String> config,
        Map<String, Double> metrics, OffsetDateTime createdAt) {

    public EvalRunResponseDto(EvalRun r) {
        this(r.getId(), r.getDatasetVersion(), r.getConfig(), r.getMetrics(), r.getCreatedAt());
    }
}
