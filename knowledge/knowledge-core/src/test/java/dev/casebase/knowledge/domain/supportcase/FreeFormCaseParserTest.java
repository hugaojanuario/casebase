package dev.casebase.knowledge.domain.supportcase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;

import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.domain.supportcase.service.FreeFormCaseParser;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import org.junit.jupiter.api.Test;

class FreeFormCaseParserTest {

    final FreeFormCaseParser parser = new FreeFormCaseParser();

    @Test
    void recognizesTheHeadingsPeopleUse() {
        CaseRequestDto c = parser.parse("""
            # Boleto duplicado

            Aberto pelo financeiro.

            ## 1. Descrição do problema
            Dois boletos para o mesmo pedido.
            ### Como reproduzir
            Clicar duas vezes.
            ## Análise / causa do erro
            Sem trava no PHP.
            ## O que foi feito
            Índice único no Oracle.
            ## Arquivos alterados
            - `src\\Boleto\\Gerador.php` - trava
            - db/indice.sql
            ## Consultas usadas
            Duplicados:
            ```oracle
            SELECT 1 FROM dual
            ```
            ## Deploy
            Janela das 22h.
            """, "2024/Boleto duplicado.md");

        assertThat(c.externalRef()).isEqualTo("2024/Boleto-duplicado");
        assertThat(c.title()).isEqualTo("Boleto duplicado");
        assertThat(c.symptom()).contains("Aberto pelo financeiro.", "Dois boletos", "### Como reproduzir", "duas vezes");
        assertThat(c.rootCause()).isEqualTo("Sem trava no PHP.");
        assertThat(c.solution()).isEqualTo("Índice único no Oracle.");
        assertThat(c.filesChanged()).containsExactly("src/Boleto/Gerador.php", "db/indice.sql");
        assertThat(c.queries()).singleElement().satisfies(q -> {
            assertThat(q.dialect()).isEqualTo(DatabaseKind.ORACLE);
            assertThat(q.description()).isEqualTo("Duplicados:");
        });
        assertThat(c.lessons()).contains("## Deploy", "Janela das 22h.", "trava");
        assertThat(c.stack()).containsExactly(Stack.PHP, Stack.ORACLE);
    }

    @Test
    void aHostileTextDoesNotHoldTheServer() {
        int size = 500_000;
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            assertThat(parser.parse("# Title" + " ".repeat(size) + "end ##\ntext", "a.md").title()).startsWith("Title");
            for (String word : new String[] {"a", "a.", "a/"}) {
                CaseRequestDto c = parser.parse("# T\n## Files\n" + word.repeat(size / word.length()) + "\nb/C.java", "a.md");
                assertThat(c.filesChanged()).containsExactly("b/C.java");
            }
        });
    }

    @Test
    void readsBoldHeadings() {
        CaseRequestDto c = parser.parse("**Problema:**\nTela branca\n\n**Solução**\nLimpar o cache", "tela_branca.md");
        assertThat(c.title()).isEqualTo("tela branca");
        assertThat(c.symptom()).isEqualTo("Tela branca");
        assertThat(c.solution()).isEqualTo("Limpar o cache");
    }

    @Test
    void keepsPlainTextWhole() {
        CaseRequestDto c = parser.parse("Reiniciei o serviço e voltou.", "servico caiu.md");
        assertThat(c.title()).isEqualTo("servico caiu");
        assertThat(c.solution()).isEqualTo("Reiniciei o serviço e voltou.");
    }

    @Test
    void usesTheFrontMatterThatIsValid() {
        CaseRequestDto c = parser.parse("---\nid: CH-9\nsystem: billing\nstack: java\nresolved_at: ontem\n---\ntexto", "a.md");
        assertThat(c.externalRef()).isEqualTo("CH-9");
        assertThat(c.system()).isEqualTo("billing");
        assertThat(c.stack()).containsExactly(Stack.JAVA);
        assertThat(c.resolvedAt()).isNull();
        assertThat(c.solution()).isEqualTo("texto");
    }

    @Test
    void refusesAFileWithoutContent() {
        assertThatThrownBy(() -> parser.parse("---\nid: 1\n---\n", "a.md")).isInstanceOf(BusinessRuleException.class);
    }
}
