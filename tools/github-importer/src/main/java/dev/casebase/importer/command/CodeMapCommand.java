package dev.casebase.importer.command;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import dev.casebase.events.RepoUpdated;
import dev.casebase.importer.codemap.SourceFile;
import dev.casebase.importer.codemap.SymbolExtractor;
import dev.casebase.importer.github.GithubClient;
import dev.casebase.importer.knowledge.KnowledgeClient;
import dev.casebase.importer.messaging.EventPublisher;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;

/** Reads the repository as a stream: nothing is extracted to disk. */
@Component
public class CodeMapCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(CodeMapCommand.class);
    private static final int BATCH = 200;
    private static final int MAX_FILE_BYTES = 1_000_000;

    private final GithubClient github;
    private final KnowledgeClient knowledge;
    private final SymbolExtractor extractor;
    private final EventPublisher events;

    public CodeMapCommand(GithubClient github, KnowledgeClient knowledge, SymbolExtractor extractor,
            EventPublisher events) {
        this.github = github;
        this.knowledge = knowledge;
        this.extractor = extractor;
        this.events = events;
    }

    @Override
    public String name() {
        return "code-map";
    }

    @Override
    public String usage() {
        return "--repo=owner/name";
    }

    @Override
    public void run(ApplicationArguments args) {
        String repo = Command.required(args, "repo");
        List<SourceFile> files = github.readTarball(repo, this::read);
        knowledge.deleteCodeMap(repo);
        for (int i = 0; i < files.size(); i += BATCH) {
            knowledge.saveCodeFiles(repo, files.subList(i, Math.min(i + BATCH, files.size())));
            log.info("{}: {} of {} files", repo, Math.min(i + BATCH, files.size()), files.size());
        }
        events.publish(new RepoUpdated(repo));
    }

    List<SourceFile> read(InputStream body) throws IOException {
        List<SourceFile> files = new ArrayList<>();
        try (TarArchiveInputStream tar = new TarArchiveInputStream(new GzipCompressorInputStream(body))) {
            TarArchiveEntry entry;
            while ((entry = tar.getNextEntry()) != null) {
                String path = entry.getName().substring(entry.getName().indexOf('/') + 1);
                if (entry.isFile() && entry.getSize() <= MAX_FILE_BYTES && extractor.accepts(path)) {
                    files.add(extractor.extract(path, new String(tar.readAllBytes(), StandardCharsets.UTF_8)));
                }
            }
        }
        return files;
    }
}
