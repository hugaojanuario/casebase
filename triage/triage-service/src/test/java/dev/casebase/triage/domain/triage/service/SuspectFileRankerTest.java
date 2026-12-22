package dev.casebase.triage.domain.triage.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import dev.casebase.triage.domain.triage.SuspectFile;
import dev.casebase.triage.infra.knowledge.CaseHit;
import dev.casebase.triage.infra.knowledge.CodeHit;
import org.junit.jupiter.api.Test;

class SuspectFileRankerTest {

    static CaseHit changed(String ref, String... files) {
        return new CaseHit(UUID.randomUUID(), ref, "t", List.of("JAVA"), null, List.of(files), 1);
    }

    @Test
    void filesSeenInSeveralPlacesComeFirst() {
        List<SuspectFile> ranked = new SuspectFileRanker().rank(
            List.of(changed("#1", "a", "b"), changed("#2", "b")), List.of(new CodeHit("r", "c"), new CodeHit("r", "b")), 3);
        assertThat(ranked).containsExactly(new SuspectFile("b", "changed in #1, #2"),
            new SuspectFile("a", "changed in #1"), new SuspectFile("c", "matches the ticket in the code map"));
    }
}
