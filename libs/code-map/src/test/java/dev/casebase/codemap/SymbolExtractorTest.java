package dev.casebase.codemap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SymbolExtractorTest {

    final SymbolExtractor extractor = new SymbolExtractor();

    @Test
    void readsJava() {
        SourceFile file = extractor.extract("src/A.java", """
            /** Copyright someone, some license */
            package a;
            /**
             * Exports <b>invoices</b> every night.
             * @author x
             */
            @Service
            public final class InvoiceExporter {
                private Map<String, List<Integer>> load(int id) { if (x) { return null; } }
                public static <T> T run() { return new Thing(); }
                interface Listener { }
            }
            """);
        assertThat(file.language()).isEqualTo("java");
        assertThat(file.symbols()).containsExactly("InvoiceExporter", "Listener", "load", "run");
        assertThat(file.summary()).isEqualTo("Exports invoices every night.");
    }

    @Test
    void readsTypeScriptAndPhp() {
        assertThat(extractor.extract("a.ts", """
            export class LoginComponent {
              constructor(private http: HttpClient) {}
              async submit(form: Form): Promise<void> {
                if (form) { }
              }
            }
            export function helper() {}
            """).symbols()).containsExactly("LoginComponent", "submit", "helper");
        assertThat(extractor.extract("a.php", """
            <?php
            abstract class Ticket extends Item {
                public static function getTypeName($nb = 0) { }
                function show() { }
            }
            """).symbols()).containsExactly("Ticket", "getTypeName", "show");
    }

    @Test
    void readsJavaScriptAndSql() {
        assertThat(extractor.extract("a.js", "class Cart {\n  total(items) {\n  }\n}\nfunction pay() {}\n").symbols())
            .containsExactly("Cart", "total", "pay");
        assertThat(extractor.extract("db/BILLING.pkb", """
            CREATE OR REPLACE PACKAGE BODY HR.PKG_BILLING AS
              PROCEDURE close_month(p_id NUMBER) IS
            END;
            create table [dbo].[Invoice] (id int);
            """).symbols()).containsExactly("PKG_BILLING", "close_month", "Invoice");
    }

    @ParameterizedTest
    @ValueSource(strings = {"  a(\n", "  a():x\n", "public ", "public \n", "  public <a\n", "  public a      "})
    void aHostileFileDoesNotHoldTheWorker(String part) {
        String source = part.repeat(500_000 / part.length()) + "\nclass Last {}";
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            extractor.extract("a.ts", source);
            assertThat(extractor.extract("A.java", source).symbols()).contains("Last");
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"\n", "<", "/**"})
    void aHostileCommentDoesNotHoldTheWorker(String part) {
        String source = "/**" + part.repeat(500_000 / part.length()) + "x*/\nclass A {}";
        assertTimeoutPreemptively(Duration.ofSeconds(10),
            () -> assertThat(extractor.extract("A.java", source).symbols()).containsExactly("A"));
    }

    @ParameterizedTest
    @CsvSource({"README.md,true", "docs/setup.MD,true", "CHANGELOG.md,false", "node_modules/a/README.md,false", "a.java,false"})
    void picksTheDocumentation(String path, boolean accepted) {
        assertThat(extractor.isDocument(path)).isEqualTo(accepted);
    }

    @ParameterizedTest
    @CsvSource({"src/A.java,true", "src/app.component.ts,true", "inc/ticket.php,true", "src/ATest.java,false",
        "src/a.spec.ts,false", "src/test/java/B.java,false", "types/x.d.ts,false", "README.md,false", "logo.png,false"})
    void picksOnlySourceFiles(String path, boolean accepted) {
        assertThat(extractor.accepts(path)).isEqualTo(accepted);
    }
}
