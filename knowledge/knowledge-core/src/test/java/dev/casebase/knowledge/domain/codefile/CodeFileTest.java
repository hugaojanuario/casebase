package dev.casebase.knowledge.domain.codefile;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CodeFileTest {

    @Test
    void splitsIdentifiersIntoWords() {
        assertThat(CodeFile.words("src/XMLHttpRequest_parser.ts getURLFor2Users"))
            .isEqualTo("src XML Http Request parser ts get URL For2 Users");
    }
}
