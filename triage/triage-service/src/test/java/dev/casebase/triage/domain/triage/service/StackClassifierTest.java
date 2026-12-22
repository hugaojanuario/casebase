package dev.casebase.triage.domain.triage.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import dev.casebase.triage.domain.triage.enums.Stack;
import dev.casebase.triage.infra.knowledge.CaseHit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StackClassifierTest {

    @ParameterizedTest
    @CsvSource(nullValues = "null", value = {
        "tela em branco,PHP ANGULAR ANGULAR,PHP",
        "ORA-01400 ao salvar,PHP,ORACLE",
        "erro no index.php,ANGULAR,PHP",
        "Caused by: NullPointerException,'',JAVA",
        "javascript button,'',null",
        "tela em branco,COBOL,OTHER",
    })
    void combinesNeighborsAndWords(String text, String neighbors, Stack expected) {
        List<CaseHit> cases = Arrays.stream(neighbors.split(" ")).filter(s -> !s.isEmpty())
            .map(s -> new CaseHit(UUID.randomUUID(), null, "t", List.of(s), null, List.of(), 1)).toList();
        assertThat(new StackClassifier().classify(text, cases)).isEqualTo(expected);
    }
}
