package dev.casebase.commons.redaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class RedactorTest {

    final Redactor redactor = new Redactor(new RedactionProperties(List.of("Acme Corp", "Acme"),
        List.of(new RedactionProperties.Rule("TICKET-\\d+", "[TICKET]"))));

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        contact john.doe@example.com now                 | contact [EMAIL] now
        cpf 123.456.789-09 blocked                       | cpf [CPF] blocked
        cpf 12345678909 blocked                          | cpf [CPF] blocked
        cnpj 11.222.333/0001-81 blocked                  | cnpj [CNPJ] blocked
        cnpj 11222333000181 blocked                      | cnpj [CNPJ] blocked
        cnpj 12.ABC.345/01DE-35 blocked                  | cnpj [CNPJ] blocked
        host 10.20.30.40 down                            | host [IP] down
        host 2001:0db8:0000:0000:0000:ff00:0042:8329 up  | host [IP] up
        url jdbc:oracle:thin:@//db:1521/PROD fails       | url [CONNECTION_STRING] fails
        url postgresql://usr:pw@db:5432/app fails        | url [CONNECTION_STRING] fails
        use Server=db1;Database=x;User Id=sa;Password=y  | use [CONNECTION_STRING]
        git https://bob:hunter2@git.example.com/r        | git https://[SECRET]@git.example.com/r
        DB_PASSWORD=hunter2 set                          | DB_PASSWORD=[SECRET] set
        my-db-password-prod=hunter2 set                  | my-db-password-prod=[SECRET] set
        a@b.com%c@d.com, (-x.y@d-e.com.br).              | [EMAIL]%[EMAIL], (-[EMAIL]).
        senha: hunter2                                   | senha: [SECRET]
        "apiKey": "abc123"                               | "apiKey": [SECRET]
        Authorization: Bearer abcdef1234567890           | Authorization: Bearer [TOKEN]
        Acme Corp and ACME                               | [REDACTED] and [REDACTED]
        see TICKET-991                                   | see [TICKET]
        """)
    void redactsSensitiveData(String input, String expected) {
        assertThat(redactor.redact(input)).isEqualTo(expected);
    }

    @Test
    void redactsWellKnownTokens() {
        String github = "ghp_" + "a1B2".repeat(9);
        String aws = "AKIA" + "ABCD1234".repeat(2);
        String jwt = "eyJ" + "hbGciOi.eyJ" + "zdWIiOi.c2ln";
        assertThat(redactor.redact(github + " " + aws + " " + jwt)).isEqualTo("[TOKEN] [TOKEN] [TOKEN]");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "order 12345678901 failed at line 1234",
        "protocol 12345678901234 not found",
        "NullPointerException in InvoiceExporter.java:42",
        "upgrade to 4.2.1 and 1.2.3.4567",
        "SELECT id FROM invoices WHERE status = 'OPEN'",
        "@Transactional on Foo::bar",
    })
    void keepsTechnicalText(String input) {
        assertThat(redactor.redact(input)).isEqualTo(input);
    }

    /** Any of these used to take from many seconds to hours. */
    @ParameterizedTest
    @ValueSource(strings = {"a", "a.", "a+", "a@", "a@a.", "password", "password-", "server=", "-eyJa", "-----BEGIN PRIVATE KEY-----"})
    void aHostileTextDoesNotHoldTheServer(String part) {
        String text = part.repeat(500_000 / part.length());
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> redactor.redact(text));
    }

    @Test
    void redactingTwiceChangesNothing() {
        String once = redactor.redact("password=abc user a@b.com Bearer abcdef1234567890 at 10.0.0.1");
        assertThat(redactor.redact(once)).isEqualTo(once);
    }
}
