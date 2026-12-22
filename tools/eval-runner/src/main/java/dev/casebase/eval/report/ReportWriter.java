package dev.casebase.eval.report;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ReportWriter {

    private final JsonMapper json;

    public ReportWriter(JsonMapper json) {
        this.json = json.rebuild().enable(SerializationFeature.INDENT_OUTPUT).build();
    }

    /** Writes {@code <out>.json} and {@code <out>.md}. */
    public void write(Report report, Path out) throws IOException {
        Files.createDirectories(out.toAbsolutePath().getParent());
        Files.writeString(out.resolveSibling(out.getFileName() + ".json"), json.writeValueAsString(report) + "\n");
        Files.writeString(out.resolveSibling(out.getFileName() + ".md"), markdown(report));
    }

    /** Adds or replaces one variant, so runs made at different times end up in the same table. */
    public void addRow(String name, String dataset, int items, Map<String, String> config, Report.Row row, Path out)
            throws IOException {
        Path file = out.resolveSibling(out.getFileName() + ".json");
        List<Report.Row> rows = new ArrayList<>();
        if (Files.exists(file)) {
            read(file).rows().stream().filter(r -> !r.variant().equals(row.variant())).forEach(rows::add);
        }
        rows.add(row);
        write(new Report(name, dataset, items, Instant.now(), config, rows), out);
    }

    public Report read(Path file) throws IOException {
        return json.readValue(Files.readAllBytes(file), Report.class);
    }

    static String markdown(Report report) {
        List<String> metrics = List.copyOf(report.rows().getFirst().metrics().keySet());
        StringBuilder md = new StringBuilder("# ").append(report.name()).append("\n\n")
            .append("- Dataset: `").append(report.dataset()).append("` (").append(report.items()).append(" items)\n")
            .append("- Date: ").append(report.createdAt()).append('\n');
        report.config().forEach((k, v) -> md.append("- ").append(k).append(": ").append(v).append('\n'));
        md.append("\n| Variant | ").append(String.join(" | ", metrics)).append(" |\n|---|")
            .append("---|".repeat(metrics.size())).append('\n');
        for (Report.Row row : report.rows()) {
            md.append("| ").append(row.variant()).append(" | ")
                .append(metrics.stream().map(m -> format(row.metrics().get(m))).collect(Collectors.joining(" | ")))
                .append(" |\n");
        }
        return md.toString();
    }

    private static String format(Double value) {
        if (value == null) {
            return "-";
        }
        return value == Math.rint(value) && value > 1 ? String.valueOf(value.longValue()) : String.valueOf(value);
    }
}
