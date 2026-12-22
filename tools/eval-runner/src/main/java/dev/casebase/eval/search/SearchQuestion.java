package dev.casebase.eval.search;

import java.util.Set;

public record SearchQuestion(String question, Set<String> expected) {
}
