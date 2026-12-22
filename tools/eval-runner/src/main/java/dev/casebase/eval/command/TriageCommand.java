package dev.casebase.eval.command;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.casebase.eval.report.Report;
import dev.casebase.eval.report.ReportWriter;
import dev.casebase.eval.triage.SourceCase;
import dev.casebase.eval.triage.TriageAnswer;
import dev.casebase.eval.triage.TriageClient;
import dev.casebase.eval.triage.TriageItem;
import dev.casebase.eval.triage.TriageMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Each run measures one variant: whatever model and prompt triage-service is running with. */
@Component
public class TriageCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(TriageCommand.class);

    private final TriageClient triage;
    private final ReportWriter reports;
    private final JsonMapper json;

    public TriageCommand(TriageClient triage, ReportWriter reports, JsonMapper json) {
        this.triage = triage;
        this.reports = reports;
        this.json = json;
    }

    @Override
    public String name() {
        return "triage";
    }

    @Override
    public String usage() {
        return "--dataset=eval/datasets/triage-v1.jsonl --cases=data/cases/a.jsonl,data/cases/b.jsonl --variant=name"
            + " --answers=data/answers/name.jsonl --out=eval/reports/triage-v1 [--note=text]";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Path dataset = Path.of(Command.required(args, "dataset"));
        String variant = Command.required(args, "variant");
        Path answersFile = Path.of(Command.required(args, "answers"));
        Map<String, SourceCase> cases = SourceCase.read(Command.required(args, "cases"), json);
        Map<String, TriageItem> items = new LinkedHashMap<>();
        Files.readAllLines(dataset).stream().map(l -> json.readValue(l, TriageItem.class))
            .forEach(i -> items.put(i.externalRef(), i));

        List<TriageAnswer> answers = answers(items, cases, answersFile);
        Map<String, Double> metrics = TriageMetrics.of(items, answers);
        log.info("{}: {}", variant, metrics);
        reports.addRow("Ticket triage", dataset.getFileName().toString(), items.size(),
            Map.of("note", Command.optional(args, "note", "-")), new Report.Row(variant, metrics),
            Path.of(Command.required(args, "out")));
        triage.saveRun(dataset.getFileName().toString(), Map.of("variant", variant,
            "model", String.valueOf(answers.getFirst().model()), "prompt", answers.getFirst().promptVersion(),
            "finishedAt", Instant.now().toString()), metrics);
    }

    /** Saved one by one, so an interrupted run continues where it stopped. */
    private List<TriageAnswer> answers(Map<String, TriageItem> items, Map<String, SourceCase> cases, Path file)
            throws Exception {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Map<String, TriageAnswer> done = new LinkedHashMap<>();
        if (Files.exists(file)) {
            Files.readAllLines(file).stream().map(l -> json.readValue(l, TriageAnswer.class))
                .filter(a -> items.containsKey(a.externalRef())).forEach(a -> done.put(a.externalRef(), a));
        }
        for (String ref : items.keySet()) {
            if (done.containsKey(ref)) {
                continue;
            }
            SourceCase source = cases.get(ref);
            if (source == null) {
                throw new IllegalArgumentException("Case not downloaded: " + ref);
            }
            TriageAnswer answer = triage.triage(source);
            Files.writeString(file, json.writeValueAsString(answer) + "\n", StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
            done.put(ref, answer);
            log.info("{} of {}: {} in {} ms", done.size(), items.size(), ref, answer.latencyMs());
        }
        return List.copyOf(done.values());
    }
}
