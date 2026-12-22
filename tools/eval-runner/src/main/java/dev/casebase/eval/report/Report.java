package dev.casebase.eval.report;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** One row per variant (search mode, prompt version, model), each one with the same metrics. */
public record Report(String name, String dataset, int items, Instant createdAt, Map<String, String> config,
        List<Row> rows) {

    public record Row(String variant, Map<String, Double> metrics) {
    }

    public Row row(String variant) {
        return rows.stream().filter(r -> r.variant().equals(variant)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Variant not in report: " + variant));
    }
}
