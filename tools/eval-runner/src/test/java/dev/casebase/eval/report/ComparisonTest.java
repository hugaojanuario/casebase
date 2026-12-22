package dev.casebase.eval.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ComparisonTest {

    static Report report(double recall, double p95) {
        return new Report("r", "d", 1, Instant.EPOCH, Map.of(),
            List.of(new Report.Row("HYBRID", Map.of("recall@5", recall, "p95 ms", p95))));
    }

    @Test
    void onlyARealQualityDropIsARegression() {
        assertThat(Comparison.regressions(report(0.8, 900), report(0.76, 10), 0.05)).isEmpty();
        assertThat(Comparison.regressions(report(0.8, 10), report(0.7, 10), 0.05)).containsExactly("HYBRID recall@5: 0.8 -> 0.7");
    }
}
