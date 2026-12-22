package dev.casebase.importer.command;

import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import dev.casebase.importer.github.CaseMapper;
import dev.casebase.importer.github.GithubClient;
import dev.casebase.importer.github.ImportedCase;
import dev.casebase.importer.github.PullRequestPage.PullRequest;
import dev.casebase.importer.github.PullRequestPage.PullRequests;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Keeps the download in a file, so loads and evaluations can be repeated without calling GitHub again. */
@Component
public class FetchCommand implements Command {

    private static final Logger log = LoggerFactory.getLogger(FetchCommand.class);

    private final GithubClient github;
    private final CaseMapper mapper;
    private final JsonMapper json;

    public FetchCommand(GithubClient github, CaseMapper mapper, JsonMapper json) {
        this.github = github;
        this.mapper = mapper;
        this.json = json;
    }

    @Override
    public String name() {
        return "fetch";
    }

    @Override
    public String usage() {
        return "--repo=owner/name --stack=java --out=data/cases/name.jsonl [--max=500] [--only=refs.txt]";
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String repo = Command.required(args, "repo");
        String stack = Command.required(args, "stack");
        Path out = Path.of(Command.required(args, "out"));
        int max = Integer.parseInt(Command.optional(args, "max", "500"));
        String only = Command.optional(args, "only", null);
        Set<String> wanted = only == null ? null : new HashSet<>(Files.readAllLines(Path.of(only)).stream()
            .filter(r -> r.startsWith(repo + "#")).toList());
        int target = wanted == null ? max : wanted.size();

        Files.createDirectories(out.toAbsolutePath().getParent());
        Set<String> seen = new HashSet<>();
        try (BufferedWriter writer = Files.newBufferedWriter(out)) {
            String cursor = null;
            PullRequests page;
            do {
                page = github.mergedPullRequests(repo, cursor).data().repository().pullRequests();
                for (PullRequest pr : page.nodes()) {
                    for (ImportedCase c : mapper.map(repo, stack, pr)) {
                        if (seen.size() < target && (wanted == null || wanted.contains(c.externalRef()))
                                && seen.add(c.externalRef())) {
                            writer.write(json.writeValueAsString(c));
                            writer.newLine();
                        }
                    }
                }
                cursor = page.pageInfo().endCursor();
                log.info("{}: {} cases", repo, seen.size());
            } while (page.pageInfo().hasNextPage() && seen.size() < target);
        }
    }
}
