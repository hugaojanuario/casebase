package dev.casebase.importer.command;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import dev.casebase.importer.dataset.TemporalSplit;
import dev.casebase.importer.dataset.TriageItem;
import dev.casebase.importer.github.ImportedCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class DatasetCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(DatasetCommand.class);

    private final JsonMapper json;

    public DatasetCommand(JsonMapper json) {
        this.json = json;
    }

    @Override
    public String name() {
        return "dataset";
    }

    @Override
    public String usage() {
        return "--in=data/cases/a.jsonl,data/cases/b.jsonl --out=eval/datasets/triage-v1.jsonl [--test-share=0.2]"
            + " [--per-repo=15]";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Path out = Path.of(Command.required(args, "out"));
        double share = Double.parseDouble(Command.optional(args, "test-share", "0.2"));
        int perRepo = Integer.parseInt(Command.optional(args, "per-repo", "15"));
        List<String> lines = new ArrayList<>();
        for (String in : Command.required(args, "in").split(",")) {
            List<ImportedCase> cases = Files.readAllLines(Path.of(in)).stream()
                .map(l -> json.readValue(l, ImportedCase.class)).toList();
            TemporalSplit split = TemporalSplit.of(cases, share, perRepo);
            split.test().forEach(c -> lines.add(json.writeValueAsString(
                new TriageItem(c.externalRef(), c.stack().getFirst().toUpperCase(), c.filesChanged()))));
            log.info("{}: {} test items; load the base with --solved-before={}", in, split.test().size(), split.cut());
        }
        Files.createDirectories(out.toAbsolutePath().getParent());
        Files.write(out, lines);
    }
}
