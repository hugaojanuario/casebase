package dev.casebase.importer.dataset;

import java.util.List;

/** Only references and expected answers: the text of the issue stays on GitHub and in the local download. */
public record TriageItem(String externalRef, String stack, List<String> files) {
}
