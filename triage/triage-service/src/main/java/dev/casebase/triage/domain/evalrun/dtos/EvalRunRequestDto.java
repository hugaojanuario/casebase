package dev.casebase.triage.domain.evalrun.dtos;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EvalRunRequestDto(@NotBlank @Size(max = 100) String datasetVersion, @NotNull Map<String, String> config,
        @NotEmpty Map<String, Double> metrics) {
}
