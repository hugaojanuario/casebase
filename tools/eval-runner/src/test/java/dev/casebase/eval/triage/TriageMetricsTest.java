package dev.casebase.eval.triage;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.casebase.eval.triage.TriageAnswer.SuspectFile;
import org.junit.jupiter.api.Test;

class TriageMetricsTest {

    static TriageAnswer answer(String ref, String stack, String... files) {
        return new TriageAnswer(ref, stack, null, List.of(files).stream().map(SuspectFile::new).toList(), true, false, "m",
            "p", 100, 10, 50, 0);
    }

    @Test
    void comparesStackAndFilesWithTheRealFix() {
        Map<String, TriageItem> items = Map.of("a", new TriageItem("a", "JAVA", Set.of("x", "y")),
            "b", new TriageItem("b", "PHP", Set.of("z")));
        assertThat(TriageMetrics.of(items, List.of(answer("a", "JAVA", "w", "y"), answer("b", "JAVA", "w"))))
            .containsEntry("stack accuracy", 0.5).containsEntry("files hit@5", 0.5).containsEntry("files MRR", 0.25)
            .containsEntry("degraded", 1.0).containsEntry("input tokens", 100.0);
    }
}
