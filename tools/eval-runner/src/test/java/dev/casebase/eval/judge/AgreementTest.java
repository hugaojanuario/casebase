package dev.casebase.eval.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import dev.casebase.eval.judge.Agreement.Pair;
import org.junit.jupiter.api.Test;

class AgreementTest {

    @Test
    void countsHowOftenBothAgree() {
        assertThat(Agreement.of(List.of(new Pair(5, 5), new Pair(3, 4), new Pair(1, 4), new Pair(3, 3))))
            .containsEntry("same score", 0.5).containsEntry("within 1 point", 0.75).containsEntry("human average", 3.0);
    }
}
