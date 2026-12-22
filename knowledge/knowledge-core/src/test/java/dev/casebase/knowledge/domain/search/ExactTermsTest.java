package dev.casebase.knowledge.domain.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ExactTermsTest {

    @ParameterizedTest
    @CsvSource({
        "ORA-01400 ao salvar o cliente,ORA-01400",
        "preencher REMEMBER_ME via liquibase,REMEMBER_ME",
        "NullPointerException in InvoiceExporter.java line 42,NullPointerException InvoiceExporter.java",
        "PDF sai sem estilo e o PDF abre,PDF",
        "a tela fica em branco depois do login,''",
    })
    void keepsOnlyWhatMustMatchExactly(String text, String expected) {
        assertThat(ExactTerms.of(text)).isEqualTo(expected);
    }
}
