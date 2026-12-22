package dev.casebase.importer.command;

import java.util.List;
import java.util.Map;

import dev.casebase.importer.knowledge.KnowledgeClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class SchemasCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(SchemasCommand.class);

    private final KnowledgeClient knowledge;
    private final JsonMapper json;

    public SchemasCommand(KnowledgeClient knowledge, JsonMapper json) {
        this.knowledge = knowledge;
        this.json = json;
    }

    @Override
    public String name() {
        return "schemas";
    }

    @Override
    public String usage() {
        return "(loads the Oracle HR and SQL Server AdventureWorks samples)";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        for (Resource file : new PathMatchingResourcePatternResolver().getResources("classpath:schemas/*.json")) {
            List<?> tables = json.readValue(file.getContentAsByteArray(), List.class);
            tables.forEach(t -> knowledge.saveTableSchema((Map<?, ?>) t));
            log.info("{}: {} tables", file.getFilename(), tables.size());
        }
    }
}
