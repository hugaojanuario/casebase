package dev.casebase.eval.report;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Quality metrics that got worse than the tolerance. Times and tokens change with the machine and are ignored. */
public final class Comparison {

    private static final List<String> QUALITY = List.of("recall@5", "hit@1", "MRR@10", "stack accuracy", "files hit@5",
        "files MRR");

    private Comparison() {
    }

    public static List<String> regressions(Report baseline, Report current, double maxDrop) {
        List<String> found = new ArrayList<>();
        for (Report.Row before : baseline.rows()) {
            Map<String, Double> after = current.row(before.variant()).metrics();
            for (String metric : QUALITY) {
                Double old = before.metrics().get(metric);
                if (old != null && old - after.getOrDefault(metric, 0.0) > maxDrop) {
                    found.add("%s %s: %s -> %s".formatted(before.variant(), metric, old, after.get(metric)));
                }
            }
        }
        return found;
    }
}
