package dev.casebase.triage.domain.triage.service;

import java.time.Duration;

import dev.casebase.triage.domain.triage.TriageResult;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class TriageMeters {

    private final MeterRegistry meters;

    public TriageMeters(MeterRegistry meters) {
        this.meters = meters;
    }

    void record(TriageResult result) {
        String model = result.model() == null ? "none" : result.model();
        meters.timer("casebase.triage", "model", model, "degraded", String.valueOf(result.degraded()),
            "cached", String.valueOf(result.cached())).record(Duration.ofMillis(result.latencyMs()));
        meters.counter("casebase.llm.tokens", "model", model, "type", "input").increment(result.inputTokens());
        meters.counter("casebase.llm.tokens", "model", model, "type", "output").increment(result.outputTokens());
        meters.counter("casebase.llm.cost", "model", model).increment(result.costUsd().doubleValue());
    }
}
