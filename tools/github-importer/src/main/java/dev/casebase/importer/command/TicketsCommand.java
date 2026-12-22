package dev.casebase.importer.command;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import dev.casebase.events.TicketOpened;
import dev.casebase.importer.github.ImportedCase;
import dev.casebase.importer.messaging.EventPublisher;
import dev.casebase.importer.triage.TriageClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class TicketsCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(TicketsCommand.class);

    private final TriageClient triage;
    private final EventPublisher events;
    private final JsonMapper json;

    public TicketsCommand(TriageClient triage, EventPublisher events, JsonMapper json) {
        this.triage = triage;
        this.events = events;
        this.json = json;
    }

    @Override
    public String name() {
        return "tickets";
    }

    @Override
    public String usage() {
        return "--in=data/cases/name.jsonl [--max=20]  (opens tickets to be triaged in the background)";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Path in = Path.of(Command.required(args, "in"));
        int max = Integer.parseInt(Command.optional(args, "max", "20"));
        List<ImportedCase> cases = Files.readAllLines(in).stream().limit(max)
            .map(l -> json.readValue(l, ImportedCase.class)).toList();
        cases.forEach(c -> events.publish(new TicketOpened(triage.openTicket(c))));
        log.info("{} tickets opened", cases.size());
    }
}
