package dev.casebase.importer.dataset;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import dev.casebase.importer.github.ImportedCase;
import org.junit.jupiter.api.Test;

class TemporalSplitTest {

    static ImportedCase opened(int day, LocalDate resolved) {
        return new ImportedCase("r#" + day, "r", "m", List.of("java"), List.of(), resolved, "t", "s", "x", List.of("f"),
            Instant.parse("2026-01-%02dT10:00:00Z".formatted(day)));
    }

    @Test
    void testIsTheRecentPartAndTheBaseKnowsNothingAboutIt() {
        List<ImportedCase> cases = IntStream.rangeClosed(1, 20)
            .mapToObj(d -> opened(d, LocalDate.of(2026, 1, d).plusDays(3))).toList();
        TemporalSplit split = TemporalSplit.of(cases, 0.2, 3);

        assertThat(split.cut()).isEqualTo("2026-01-17");
        assertThat(split.test()).extracting(ImportedCase::externalRef).containsExactly("r#17", "r#18", "r#19");
        assertThat(cases.stream().filter(c -> TemporalSplit.inBase(c, split.cut()))).extracting(ImportedCase::externalRef)
            .hasSize(13).endsWith("r#13");
    }
}
