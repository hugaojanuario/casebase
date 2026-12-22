package dev.casebase.triage.domain.triage.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import dev.casebase.triage.domain.triage.SuspectFile;
import dev.casebase.triage.infra.knowledge.CaseDetail;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class PromptBuilder {

    private static final int MAX_TICKET = 6000;
    private static final int MAX_FIELD = 500;

    private final String version;
    private final ClassPathResource template;

    public PromptBuilder(@Value("${casebase.triage.prompt-version}") String version) {
        this.version = version;
        this.template = new ClassPathResource("prompts/" + version + ".st");
        if (!template.exists()) {
            throw new IllegalArgumentException("Prompt not found: " + version);
        }
    }

    public String version() {
        return version;
    }

    public String build(String ticket, List<CaseDetail> cases, List<SuspectFile> files) {
        String solved = cases.stream().map(PromptBuilder::describe).collect(Collectors.joining("\n\n"));
        String numbered = IntStream.range(0, files.size()).mapToObj(i -> (i + 1) + ". " + files.get(i).path())
            .collect(Collectors.joining("\n"));
        return new PromptTemplate(template).render(Map.of("ticket", limit(ticket, MAX_TICKET),
            "cases", solved.isEmpty() ? "(none)" : solved, "files", numbered.isEmpty() ? "(none)" : numbered));
    }

    private static String describe(CaseDetail c) {
        StringBuilder text = new StringBuilder("Title: ").append(c.title());
        append(text, "Symptom", c.symptom());
        append(text, "Root cause", c.rootCause());
        append(text, "Solution", c.solution());
        return text.toString();
    }

    private static void append(StringBuilder text, String label, String value) {
        if (value != null && !value.isBlank()) {
            text.append('\n').append(label).append(": ").append(limit(value.replaceAll("\\s+", " "), MAX_FIELD));
        }
    }

    private static String limit(String text, int max) {
        return text.length() > max ? text.substring(0, max) + "..." : text;
    }
}
