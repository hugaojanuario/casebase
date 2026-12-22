package dev.casebase.eval.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class RankingMetricsTest {

    @Test
    void findsTheFirstExpectedItem() {
        assertThat(RankingMetrics.firstHit(List.of("a", "b", "c"), Set.of("c", "b"))).isEqualTo(2);
        assertThat(RankingMetrics.firstHit(List.of("a"), Set.of("z"))).isZero();
    }

    @Test
    void measuresRecallHitsAndMrr() {
        assertThat(RankingMetrics.recallAt(2, List.of("a", "b", "c"), Set.of("b", "c"))).isEqualTo(0.5);
        assertThat(RankingMetrics.hitAt(5, List.of(1, 5, 6, 0))).isEqualTo(0.5);
        assertThat(RankingMetrics.mrr(List.of(1, 2, 0))).isEqualTo(0.5, within(1e-9));
        assertThat(RankingMetrics.percentile(List.of(5L, 1L, 3L, 2L, 4L), 95)).isEqualTo(5);
        assertThat(RankingMetrics.percentile(List.of(5L, 1L, 3L, 2L, 4L), 50)).isEqualTo(3);
    }

    @Test
    void writesAMarkdownTable() {
        Report report = new Report("Search", "d.jsonl", 2, Instant.EPOCH, Map.of("model", "x"),
            List.of(new Report.Row("HYBRID", Map.of("MRR", 0.5))));
        assertThat(ReportWriter.markdown(report)).contains("| Variant | MRR |\n|---|---|\n| HYBRID | 0.5 |");
    }
}
