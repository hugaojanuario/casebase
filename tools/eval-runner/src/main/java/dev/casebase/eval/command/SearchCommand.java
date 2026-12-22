package dev.casebase.eval.command;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.casebase.eval.knowledge.KnowledgeClient;
import dev.casebase.eval.knowledge.KnowledgeClient.CaseHit;
import dev.casebase.eval.report.RankingMetrics;
import dev.casebase.eval.report.Report;
import dev.casebase.eval.report.ReportWriter;
import dev.casebase.eval.search.SearchQuestion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class SearchCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(SearchCommand.class);
    private static final int DEPTH = 10;

    private final KnowledgeClient knowledge;
    private final ReportWriter reports;
    private final JsonMapper json;

    public SearchCommand(KnowledgeClient knowledge, ReportWriter reports, JsonMapper json) {
        this.knowledge = knowledge;
        this.reports = reports;
        this.json = json;
    }

    @Override
    public String name() {
        return "search";
    }

    @Override
    public String usage() {
        return "--dataset=eval/datasets/search-v1.jsonl --out=eval/reports/search-v1 [--modes=FULL_TEXT,VECTOR,HYBRID]"
            + " [--note=text]";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Path dataset = Path.of(Command.required(args, "dataset"));
        Path out = Path.of(Command.required(args, "out"));
        String[] modes = Command.optional(args, "modes", "FULL_TEXT,VECTOR,HYBRID").split(",");
        List<SearchQuestion> questions = Files.readAllLines(dataset).stream().filter(l -> !l.isBlank())
            .map(l -> json.readValue(l, SearchQuestion.class)).toList();

        List<Report.Row> rows = new ArrayList<>();
        for (String mode : modes) {
            rows.add(new Report.Row(mode, measure(questions, mode)));
            log.info("{}: {}", mode, rows.getLast().metrics());
        }
        reports.write(new Report("Case search", dataset.getFileName().toString(), questions.size(), Instant.now(),
            Map.of("note", Command.optional(args, "note", "-")), rows), out);
    }

    private Map<String, Double> measure(List<SearchQuestion> questions, String mode) {
        List<Integer> positions = new ArrayList<>();
        List<Double> recall = new ArrayList<>();
        List<Long> latencies = new ArrayList<>();
        for (SearchQuestion q : questions) {
            long start = System.nanoTime();
            List<String> refs = knowledge.searchCases(q.question(), mode, DEPTH).stream().map(CaseHit::externalRef)
                .toList();
            latencies.add((System.nanoTime() - start) / 1_000_000);
            int position = RankingMetrics.firstHit(refs, q.expected());
            positions.add(position);
            recall.add(RankingMetrics.recallAt(5, refs, q.expected()));
            log.debug("{} position={} {}", mode, position, q.question());
        }
        Map<String, Double> metrics = new LinkedHashMap<>();
        metrics.put("recall@5", RankingMetrics.round(RankingMetrics.average(recall)));
        metrics.put("hit@1", RankingMetrics.round(RankingMetrics.hitAt(1, positions)));
        metrics.put("MRR@10", RankingMetrics.round(RankingMetrics.mrr(positions)));
        metrics.put("p50 ms", (double) RankingMetrics.percentile(latencies, 50));
        metrics.put("p95 ms", (double) RankingMetrics.percentile(latencies, 95));
        return metrics;
    }
}
