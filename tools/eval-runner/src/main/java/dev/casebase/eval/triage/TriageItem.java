package dev.casebase.eval.triage;

import java.util.Set;

public record TriageItem(String externalRef, String stack, Set<String> files) {
}
