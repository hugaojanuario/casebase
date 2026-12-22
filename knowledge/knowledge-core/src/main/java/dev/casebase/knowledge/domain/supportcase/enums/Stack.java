package dev.casebase.knowledge.domain.supportcase.enums;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum Stack {

    JAVA, ANGULAR, PHP, ORACLE, SQLSERVER, POSTGRES, JAVASCRIPT, OTHER;

    @JsonCreator
    public static Stack from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String key = value.strip().toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        return switch (key) {
            case "JAVA", "SPRING", "KOTLIN" -> JAVA;
            case "ANGULAR", "TYPESCRIPT" -> ANGULAR;
            case "PHP", "LARAVEL", "SYMFONY" -> PHP;
            case "ORACLE", "PLSQL" -> ORACLE;
            case "SQLSERVER", "MSSQL", "TSQL" -> SQLSERVER;
            case "POSTGRES", "POSTGRESQL" -> POSTGRES;
            case "JAVASCRIPT", "JS" -> JAVASCRIPT;
            default -> OTHER;
        };
    }

    public static List<String> names(Collection<Stack> stacks) {
        return stacks == null ? List.of()
            : stacks.stream().filter(Objects::nonNull).distinct().map(Enum::name).toList();
    }

    public static List<Stack> parse(Collection<String> names) {
        return names == null ? List.of()
            : names.stream().map(Stack::from).filter(Objects::nonNull).distinct().toList();
    }
}
