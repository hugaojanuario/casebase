package dev.casebase.eval.report;

import java.util.List;
import java.util.Set;

/** Metrics over ranked lists. Position is 1-based and 0 means not found. */
public final class RankingMetrics {

    private RankingMetrics() {
    }

    public static int firstHit(List<String> ranked, Set<String> expected) {
        for (int i = 0; i < ranked.size(); i++) {
            if (expected.contains(ranked.get(i))) {
                return i + 1;
            }
        }
        return 0;
    }

    public static double recallAt(int k, List<String> ranked, Set<String> expected) {
        long found = ranked.stream().limit(k).distinct().filter(expected::contains).count();
        return expected.isEmpty() ? 0 : (double) found / expected.size();
    }

    public static double hitAt(int k, List<Integer> positions) {
        return average(positions.stream().map(p -> p > 0 && p <= k ? 1.0 : 0.0).toList());
    }

    public static double mrr(List<Integer> positions) {
        return average(positions.stream().map(p -> p > 0 ? 1.0 / p : 0.0).toList());
    }

    public static double average(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    public static long percentile(List<Long> values, int percentile) {
        if (values.isEmpty()) {
            return 0;
        }
        List<Long> sorted = values.stream().sorted().toList();
        return sorted.get(Math.max(0, (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1));
    }

    public static double round(double value) {
        return Math.round(value * 1000) / 1000.0;
    }
}
