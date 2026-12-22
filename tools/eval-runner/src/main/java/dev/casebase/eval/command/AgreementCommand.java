package dev.casebase.eval.command;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import dev.casebase.eval.command.JudgeCommand.Scored;
import dev.casebase.eval.judge.Agreement;
import dev.casebase.eval.report.Report;
import dev.casebase.eval.report.ReportWriter;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class AgreementCommand implements Command {

    private final ReportWriter reports;
    private final JsonMapper json;

    public AgreementCommand(ReportWriter reports, JsonMapper json) {
        this.reports = reports;
        this.json = json;
    }

    @Override
    public String name() {
        return "agreement";
    }

    @Override
    public String usage() {
        return "--scores=data/scores/name.jsonl --out=eval/reports/judge-agreement-v1"
            + "  (fill in \"human\" with your own 1-5 score in at least 20 lines first)";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        List<Agreement.Pair> pairs = Files.readAllLines(Path.of(Command.required(args, "scores"))).stream()
            .map(l -> json.readValue(l, Scored.class)).filter(s -> s.human() != null)
            .map(s -> new Agreement.Pair(s.human(), s.judge())).toList();
        if (pairs.isEmpty()) {
            throw new IllegalArgumentException("No line has a human score");
        }
        reports.addRow("Judge against a person", "human scores", pairs.size(), Map.of(),
            new Report.Row("judge", Agreement.of(pairs)), Path.of(Command.required(args, "out")));
    }
}
