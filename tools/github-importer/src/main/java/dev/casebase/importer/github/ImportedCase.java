package dev.casebase.importer.github;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Same fields as the knowledge-api case, plus when the issue was opened, used to split base and test data. */
public record ImportedCase(String externalRef, String system, String module, List<String> stack, List<String> tags,
        LocalDate resolvedAt, String title, String symptom, String solution, List<String> filesChanged,
        Instant openedAt) {
}
