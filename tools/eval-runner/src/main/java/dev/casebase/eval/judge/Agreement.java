package dev.casebase.eval.judge;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.casebase.eval.report.RankingMetrics;

/** How close the judge is to a person. Without this check, its scores say nothing. */
public final class Agreement {

    private Agreement() {
    }

    public record Pair(int human, int judge) {
    }

    public static Map<String, Double> of(List<Pair> pairs) {
        Map<String, Double> metrics = new LinkedHashMap<>();
        metrics.put("same score", share(pairs, 0));
        metrics.put("within 1 point", share(pairs, 1));
        metrics.put("human average", average(pairs.stream().map(p -> (double) p.human()).toList()));
        metrics.put("judge average", average(pairs.stream().map(p -> (double) p.judge()).toList()));
        return metrics;
    }

    private static double share(List<Pair> pairs, int distance) {
        return average(pairs.stream().map(p -> Math.abs(p.human() - p.judge()) <= distance ? 1.0 : 0.0).toList());
    }

    private static double average(List<Double> values) {
        return RankingMetrics.round(RankingMetrics.average(values));
    }
}
