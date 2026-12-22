package dev.casebase.eval.triage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import dev.casebase.eval.report.RankingMetrics;

public final class TriageMetrics {

    private TriageMetrics() {
    }

    public static Map<String, Double> of(Map<String, TriageItem> items, List<TriageAnswer> answers) {
        List<Double> stack = new ArrayList<>();
        List<Integer> positions = new ArrayList<>();
        for (TriageAnswer a : answers) {
            TriageItem item = items.get(a.externalRef());
            stack.add(item.stack().equals(a.stack()) ? 1.0 : 0.0);
            positions.add(RankingMetrics.firstHit(a.files(), item.files()));
        }
        List<Long> latencies = answers.stream().map(TriageAnswer::latencyMs).toList();
        Map<String, Double> metrics = new LinkedHashMap<>();
        metrics.put("stack accuracy", RankingMetrics.round(RankingMetrics.average(stack)));
        metrics.put("files hit@5", RankingMetrics.round(RankingMetrics.hitAt(5, positions)));
        metrics.put("files MRR", RankingMetrics.round(RankingMetrics.mrr(positions)));
        metrics.put("degraded", RankingMetrics.round(average(answers, a -> a.degraded() ? 1 : 0)));
        metrics.put("p50 ms", (double) RankingMetrics.percentile(latencies, 50));
        metrics.put("p95 ms", (double) RankingMetrics.percentile(latencies, 95));
        metrics.put("input tokens", (double) Math.round(average(answers, TriageAnswer::inputTokens)));
        metrics.put("output tokens", (double) Math.round(average(answers, TriageAnswer::outputTokens)));
        metrics.put("USD per triage", Math.round(average(answers, TriageAnswer::costUsd) * 1e6) / 1e6);
        return metrics;
    }

    private static double average(List<TriageAnswer> answers, ToDoubleFunction<TriageAnswer> value) {
        return answers.stream().mapToDouble(value).average().orElse(0);
    }
}
