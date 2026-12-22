package dev.casebase.knowledge.domain.supportcase;

import static org.assertj.core.api.Assertions.assertThat;

import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StackTest {

    @ParameterizedTest
    @CsvSource({"java,JAVA", "SQL Server,SQLSERVER", "pl/sql,ORACLE", "PostgreSQL,POSTGRES", "TypeScript,ANGULAR",
        "cobol,OTHER", "'',"})
    void readsCommonNames(String name, Stack expected) {
        assertThat(Stack.from(name)).isEqualTo(expected);
    }
}
