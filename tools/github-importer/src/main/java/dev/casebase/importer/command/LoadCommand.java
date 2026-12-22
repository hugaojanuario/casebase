package dev.casebase.importer.command;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import dev.casebase.importer.github.ImportedCase;
import dev.casebase.importer.knowledge.KnowledgeClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class LoadCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(LoadCommand.class);

    private final KnowledgeClient knowledge;
    private final JsonMapper json;

    public LoadCommand(KnowledgeClient knowledge, JsonMapper json) {
        this.knowledge = knowledge;
        this.json = json;
    }

    @Override
    public String name() {
        return "load";
    }

    @Override
    public String usage() {
        return "--in=data/cases/name.jsonl [--opened-before=2026-10-01] [--threads=4]";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Path in = Path.of(Command.required(args, "in"));
        Instant before = LocalDate.parse(Command.optional(args, "opened-before", "9999-01-01"))
            .atStartOfDay(ZoneOffset.UTC).toInstant();
        int threads = Integer.parseInt(Command.optional(args, "threads", "4"));

        List<ImportedCase> cases = Files.readAllLines(in).stream().map(l -> json.readValue(l, ImportedCase.class))
            .filter(c -> c.openedAt().isBefore(before)).toList();
        AtomicInteger failed = new AtomicInteger();
        long start = System.nanoTime();
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            cases.forEach(c -> pool.submit(() -> register(c, failed)));
        }
        double seconds = (System.nanoTime() - start) / 1e9;
        log.info("{} cases sent in {}s ({} per second), {} failed", cases.size(), Math.round(seconds),
            Math.round(cases.size() / seconds * 10) / 10.0, failed);
    }

    private void register(ImportedCase c, AtomicInteger failed) {
        try {
            knowledge.register(c);
        } catch (RestClientException e) {
            failed.incrementAndGet();
            log.warn("{}: {}", c.externalRef(), e.getMessage());
        }
    }
}
