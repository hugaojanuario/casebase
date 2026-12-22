package dev.casebase.triage.domain.triage.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import dev.casebase.triage.domain.triage.enums.Stack;
import dev.casebase.triage.infra.knowledge.CaseHit;
import org.springframework.stereotype.Component;

/** Similar cases vote with the stack they had, and words that only one stack uses weigh more than the best case. */
@Component
public class StackClassifier {

    private static final double WORD_WEIGHT = 1.5;

    private static final Map<Stack, Pattern> SIGNALS = new EnumMap<>(Map.of(
        Stack.JAVA, words("\\.java\\b|\\bjava\\.|\\bjava\\b|exception in thread|caused by:|nullpointerexception|\\bspring\\b"
            + "|\\bhibernate\\b|\\bquarkus\\b|\\bmaven\\b|\\bjvm\\b"),
        Stack.ANGULAR, words("\\bangular\\b|\\bng\\d{4}\\b|\\brxjs\\b|\\bngmodel\\b|\\.component\\.ts\\b|\\bngif\\b"),
        Stack.PHP, words("\\bphp\\b|\\.php\\b|\\bsymfony\\b|\\blaravel\\b|\\bcomposer\\b|\\btwig\\b"),
        Stack.ORACLE, words("\\bora-\\d{5}\\b|\\boracle\\b|\\bpl/?sql\\b"),
        Stack.SQLSERVER, words("\\bsql ?server\\b|\\bt-?sql\\b|\\bmssql\\b"),
        Stack.POSTGRES, words("\\bpostgres(?:ql)?\\b|\\bpsql\\b")));

    public Stack classify(String text, List<CaseHit> neighbors) {
        Map<Stack, Double> votes = new EnumMap<>(Stack.class);
        for (int i = 0; i < neighbors.size(); i++) {
            double weight = 1.0 / (i + 1);
            neighbors.get(i).stack().forEach(s -> votes.merge(parse(s), weight, Double::sum));
        }
        SIGNALS.forEach((stack, pattern) -> {
            if (pattern.matcher(text).find()) {
                votes.merge(stack, WORD_WEIGHT, Double::sum);
            }
        });
        return votes.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    private static Stack parse(String name) {
        try {
            return Stack.valueOf(name);
        } catch (IllegalArgumentException e) {
            return Stack.OTHER;
        }
    }

    private static Pattern words(String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }
}
