package dev.casebase.eval.command;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dev.casebase.eval.judge.Judge;
import dev.casebase.eval.judge.Verdict;
import dev.casebase.eval.report.RankingMetrics;
import dev.casebase.eval.report.Report;
import dev.casebase.eval.report.ReportWriter;
import dev.casebase.eval.triage.SourceCase;
import dev.casebase.eval.triage.TriageAnswer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class JudgeCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(JudgeCommand.class);

    public record Scored(String externalRef, String probableCause, String solution, int judge, String reason,
            Integer human) {
    }

    private final ObjectProvider<Judge> judge;
    private final ReportWriter reports;
    private final JsonMapper json;
    private final String model;

    public JudgeCommand(ObjectProvider<Judge> judge, ReportWriter reports, JsonMapper json,
            @Value("${eval.judge-model}") String model) {
        this.judge = judge;
        this.reports = reports;
        this.json = json;
        this.model = model;
    }

    @Override
    public String name() {
        return "judge";
    }

    @Override
    public String usage() {
        return "--answers=data/answers/name.jsonl --cases=data/cases/a.jsonl --variant=name"
            + " --scores=data/scores/name.jsonl --out=eval/reports/judge-v1";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String variant = Command.required(args, "variant");
        Path scoresFile = Path.of(Command.required(args, "scores"));
        Map<String, SourceCase> cases = SourceCase.read(Command.required(args, "cases"), json);
        List<TriageAnswer> answers = Files.readAllLines(Path.of(Command.required(args, "answers"))).stream()
            .map(l -> json.readValue(l, TriageAnswer.class)).filter(a -> a.probableCause() != null).toList();
        if (answers.stream().anyMatch(a -> model.equals(a.model()))) {
            throw new IllegalArgumentException("The judge must be a different model: " + model);
        }

        List<Scored> scores = new ArrayList<>();
        for (TriageAnswer a : answers) {
            SourceCase c = cases.get(a.externalRef());
            Verdict verdict = judge.getObject().score(c, a.probableCause());
            scores.add(new Scored(a.externalRef(), a.probableCause(), c.solution(), verdict.score(), verdict.reason(), null));
            log.info("{} of {}: {} = {}", scores.size(), answers.size(), a.externalRef(), verdict.score());
        }
        Files.createDirectories(scoresFile.toAbsolutePath().getParent());
        Files.write(scoresFile, scores.stream().map(json::writeValueAsString).toList());

        List<Double> values = scores.stream().map(s -> (double) s.judge()).toList();
        reports.addRow("Probable cause, scored by a model", Path.of(Command.required(args, "answers")).getFileName().toString(),
            scores.size(), Map.of("judge", model), new Report.Row(variant, Map.of(
                "judge average (1-5)", RankingMetrics.round(RankingMetrics.average(values)),
                "score 4 or 5", RankingMetrics.round(RankingMetrics.average(values.stream().map(v -> v >= 4 ? 1.0 : 0.0).toList())))),
            Path.of(Command.required(args, "out")));
    }
}
