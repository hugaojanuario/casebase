package dev.casebase.knowledge.domain.supportcase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.time.LocalDate;

import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.domain.supportcase.service.TicketReportParser;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import org.junit.jupiter.api.Test;

class TicketReportParserTest {

    static final String REPORT = """
        # Chamado 4242 — Nota fiscal sai sem endereço

        | Campo | Valor |
        |---|---|
        | Chamado | 4242 |
        | GMUD | 777 |
        | Data | 10/12/2026 |
        | Status final | Resolvido |
        | Sistema / módulo | loja / notas |
        | Solicitante / área | Não identificado na sessão |

        ## 1. Resumo
        Endereço nulo quebrava a exportação.

        ## 2. Problema relatado
        A exportação devolve ORA-01400.

        ## 3. Contexto técnico
        - Projeto demo em PHP

        ## 4. Linha de raciocínio / investigação
        Hipótese do fuso horário descartada.

        ## 5. Causa raiz
        O cliente não tinha endereço.

        ## 6. Decisões tomadas
        Validar no cadastro.

        ## 7. Queries e comandos
        ### Que funcionaram
        Clientes sem endereço:
        ```sql
        SELECT id FROM clientes WHERE endereco IS NULL
        ```
        Resultado: 3 linhas

        Limpar o cache:
        ```bash
        # limpa
        php bin/console cache:clear
        ```
        Resultado obtido:
        ```
        SELECT ok
        ```

        Notas do dia:
        ```sql
        SELECT * FROM notas
        ```
        ### Que não funcionaram / foram descartados
        ```sql
        SELECT * FROM log_errado
        ```

        ## 8. Alterações realizadas
        - `src/Nota/Exportador.php`: valida o endereço. O Exportador.php antigo não validava.

        ## 9. Deploy / GMUD
        Não se aplica

        ## 10. Validação
        Testado em homologação.

        ## 11. Pendências, riscos e pontos de atenção
        Avisar o financeiro.

        ## 12. Se o chamado voltar
        Olhar o cadastro primeiro.

        ## 13. Glossário
        Não se aplica.

        ## 14. Instruções para o Claude que ler este arquivo
        Abrir o Exportador.
        """;

    final TicketReportParser parser = new TicketReportParser();

    @Test
    void readsTheFieldsAndEachSection() {
        CaseRequestDto c = parser.parse(REPORT);

        assertThat(c.externalRef()).isEqualTo("4242");
        assertThat(c.title()).isEqualTo("Nota fiscal sai sem endereço");
        assertThat(c.system()).isEqualTo("loja");
        assertThat(c.module()).isEqualTo("notas");
        assertThat(c.resolvedAt()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(c.tags()).containsExactly("GMUD 777");
        assertThat(c.stack()).containsExactly(Stack.PHP, Stack.ORACLE);
        assertThat(c.symptom()).startsWith("A exportação devolve").contains("Endereço nulo quebrava").doesNotContain("voltar");
        assertThat(c.rootCause()).isEqualTo("O cliente não tinha endereço.");
        assertThat(c.solution()).contains("valida o endereço", "Validar no cadastro", "homologação")
            .doesNotContain("Status:", "### Deploy");
        assertThat(c.filesChanged()).containsExactly("src/Nota/Exportador.php");
        assertThat(c.lessons()).startsWith("### Se o chamado voltar\nOlhar o cadastro")
            .contains("fuso horário descartada", "log_errado", "cache:clear", "Abrir o Exportador").doesNotContain("Glossário");
    }

    @Test
    void keepsOnlyTheQueriesThatWorked() {
        CaseRequestDto c = parser.parse(REPORT);

        assertThat(c.queries()).hasSize(2);
        assertThat(c.queries().getFirst().dialect()).isEqualTo(DatabaseKind.ORACLE);
        assertThat(c.queries().getFirst().sql()).startsWith("SELECT id");
        assertThat(c.queries().getFirst().description()).isEqualTo("Clientes sem endereço:\n\nResultado: 3 linhas");
        assertThat(c.queries().getLast().description()).isEqualTo("Notas do dia:");
    }

    @Test
    void saysWhenTheTicketIsStillOpen() {
        CaseRequestDto c = parser.parse(REPORT.replace("| Resolvido |", "| Pendente |")
            .replace("O cliente não tinha endereço.", "Não identificado na sessão")
            .replaceAll("(?s)## 8\\..*?(?=## 11)", "## 8. Alterações realizadas\nNão se aplica\n\n"));

        assertThat(c.tags()).contains("Pendente");
        assertThat(c.rootCause()).isNull();
        assertThat(c.solution()).startsWith("Status: Pendente");
        assertThat(c.filesChanged()).isEmpty();
    }

    @Test
    void acceptsWindowsLineBreaksAndIncompleteReports() {
        CaseRequestDto c = parser.parse("# Chamado 9\r\n\r\n## 2. Problema relatado\r\nTela branca\r\n\r\n## 5. Causa raiz\r\nCache\r\n");

        assertThat(c.externalRef()).isEqualTo("9");
        assertThat(c.symptom()).isEqualTo("Tela branca");
        assertThat(c.solution()).isEqualTo("Nenhuma alteração registrada.");
        assertThat(c.queries()).isEmpty();
    }

    @Test
    void aHostileTextDoesNotHoldTheServer() {
        int size = 500_000;
        String start = "# Chamado 9\n## 2. Problema relatado\nx\n## 5. Causa raiz\n" + "*".repeat(size) + "x\n## 7. Queries\n";
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            assertThat(parser.parse(start + "```sql\n".repeat(size / 7)).queries()).isEmpty();
            assertThat(parser.parse(start + "###" + " ".repeat(size) + "x").queries()).isEmpty();
            assertThat(parser.parse(start + "```sql\nselect 1\n```\n".repeat(size / 20)).queries()).hasSize(size / 20);
        });
    }

    @Test
    void leavesOtherFormatsAlone() {
        assertThat(parser.parse(CaseMarkdownParserTest.PORTUGUESE)).isNull();
        assertThat(parser.parse("# Boleto\n## Problema\nx\n## Causa\ny")).isNull();
    }
}
