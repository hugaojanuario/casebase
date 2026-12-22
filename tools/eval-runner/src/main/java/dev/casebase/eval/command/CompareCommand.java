package dev.casebase.eval.command;

import java.nio.file.Path;
import java.util.List;

import dev.casebase.eval.report.Comparison;
import dev.casebase.eval.report.ReportWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;

@Component
public class CompareCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(CompareCommand.class);

    private final ReportWriter reports;

    public CompareCommand(ReportWriter reports) {
        this.reports = reports;
    }

    @Override
    public String name() {
        return "compare";
    }

    @Override
    public String usage() {
        return "--baseline=eval/reports/a.json --current=data/b.json [--max-drop=0.05]  (fails when quality drops)";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        List<String> regressions = Comparison.regressions(reports.read(Path.of(Command.required(args, "baseline"))),
            reports.read(Path.of(Command.required(args, "current"))),
            Double.parseDouble(Command.optional(args, "max-drop", "0.05")));
        if (!regressions.isEmpty()) {
            throw new IllegalStateException("Quality dropped:\n" + String.join("\n", regressions));
        }
        log.info("No regression");
    }
}
