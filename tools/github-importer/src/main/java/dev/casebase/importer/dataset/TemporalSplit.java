package dev.casebase.importer.dataset;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import dev.casebase.importer.github.ImportedCase;

/**
 * Recent issues are the test and older ones the base. A base case must have been solved before the first test issue was
 * opened, so the base never contains knowledge from the future.
 */
public record TemporalSplit(LocalDate cut, List<ImportedCase> test) {

    public static TemporalSplit of(List<ImportedCase> cases, double testShare, int maxTest) {
        List<ImportedCase> sorted = cases.stream().sorted(Comparator.comparing(ImportedCase::openedAt)).toList();
        LocalDate cut = sorted.get((int) (sorted.size() * (1 - testShare))).openedAt().atZone(ZoneOffset.UTC).toLocalDate();
        List<ImportedCase> recent = sorted.stream()
            .filter(c -> !c.openedAt().atZone(ZoneOffset.UTC).toLocalDate().isBefore(cut)).toList();
        int size = Math.min(maxTest, recent.size());
        return new TemporalSplit(cut, IntStream.range(0, size).mapToObj(i -> recent.get(i * recent.size() / size)).toList());
    }

    public static boolean inBase(ImportedCase c, LocalDate cut) {
        return c.resolvedAt().isBefore(cut);
    }
}
