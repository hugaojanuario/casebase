package dev.casebase.knowledge.domain.supportcase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.time.LocalDate;

import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.domain.supportcase.service.CaseMarkdownParser;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.commons.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CaseMarkdownParserTest {

    static final String PORTUGUESE = """
        ---
        id: CASE-2026-0001
        system: billing
        module: invoice-export
        stack: [java, oracle]
        tags: [nullpointer, batch]
        resolved_at: 2026-12-10
        ---

        # Exportação de notas falha sem endereço

        ## Sintoma
        O job para com erro.

        ```
        ## not a heading
        ```

        ## Causa raiz
        Endereço nulo.

        ## Solução
        Validação antes de exportar.

        ## Arquivos alterados
        - src/main/java/InvoiceExporter.java
        - `src/main/java/Address.java`

        ## Queries
        Clientes sem endereço:
        ```sql
        SELECT id FROM customers WHERE address_id IS NULL
        ```

        ## Lições
        Validar no cadastro.
        """;

    final CaseMarkdownParser parser = new CaseMarkdownParser();

    @Test
    void readsPortugueseHeadings() {
        CaseRequestDto c = parser.parse(PORTUGUESE);

        assertThat(c.externalRef()).isEqualTo("CASE-2026-0001");
        assertThat(c.system()).isEqualTo("billing");
        assertThat(c.module()).isEqualTo("invoice-export");
        assertThat(c.stack()).containsExactly(Stack.JAVA, Stack.ORACLE);
        assertThat(c.tags()).containsExactly("nullpointer", "batch");
        assertThat(c.resolvedAt()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(c.title()).isEqualTo("Exportação de notas falha sem endereço");
        assertThat(c.symptom()).startsWith("O job para").contains("## not a heading");
        assertThat(c.rootCause()).isEqualTo("Endereço nulo.");
        assertThat(c.filesChanged()).containsExactly("src/main/java/InvoiceExporter.java", "src/main/java/Address.java");
        assertThat(c.queries()).singleElement().satisfies(q -> {
            assertThat(q.dialect()).isEqualTo(DatabaseKind.ORACLE);
            assertThat(q.description()).isEqualTo("Clientes sem endereço:");
            assertThat(q.sql()).startsWith("SELECT id");
        });
        assertThat(c.lessons()).isEqualTo("Validar no cadastro.");
    }

    @Test
    void readsEnglishHeadingsAndWindowsLineBreaks() {
        CaseRequestDto c = parser.parse("""
            ---
            stack: php
            ---
            # Login loop
            ## Symptom
            Redirects forever.
            ## Root cause
            Cookie domain.
            ## Solution
            Fixed the domain.
            ## Changed files
            * config/session.php
            """.replace("\n", "\r\n"));

        assertThat(c.externalRef()).isNull();
        assertThat(c.stack()).containsExactly(Stack.PHP);
        assertThat(c.rootCause()).isEqualTo("Cookie domain.");
        assertThat(c.filesChanged()).containsExactly("config/session.php");
        assertThat(c.queries()).isEmpty();
    }

    /** Sixteen lines like these become gigabytes when the tags are written as text. */
    @Test
    void refusesNestedAliases() {
        assertThatThrownBy(() -> parser.parse("""
            ---
            a: &a [x, x]
            b: &b [*a, *a]
            tags: [*b, *b]
            ---
            # T
            ## Symptom
            x
            ## Solution
            y""")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void aHostileTextDoesNotHoldTheServer() {
        String start = "---\nid: 1\n---\n# T\n## Symptom\nx\n## Solution\ny\n";
        int size = 500_000;
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            assertThat(parser.parse(start + "## Changed files\nx" + "\n".repeat(size) + "- a.java").filesChanged())
                .containsExactly("a.java");
            assertThat(parser.parse(start + "## Changed files\n- a" + " ".repeat(size) + "`b").filesChanged()).isEmpty();
            assertThat(parser.parse(start + "## Queries\n" + "```sql\n".repeat(size / 7)).queries()).isEmpty();
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "# No front matter\n## Symptom\nx\n## Solution\ny",
        "---\nid: 1\n---\n## Symptom\nx\n## Solution\ny",
        "---\nid: 1\n---\n# Title\n## Solution\ny",
        "---\nid: 1\n---\n# Title\n## Symptom\nx",
        "---\nresolved_at: yesterday\n---\n# T\n## Symptom\nx\n## Solution\ny",
        "---\nid: [\n---\n# T\n## Symptom\nx\n## Solution\ny",
    })
    void rejectsIncompleteCases(String markdown) {
        assertThatThrownBy(() -> parser.parse(markdown)).isInstanceOf(BusinessRuleException.class);
    }
}
