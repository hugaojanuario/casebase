package dev.casebase.importer.github;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import dev.casebase.importer.github.PullRequestPage.File;
import dev.casebase.importer.github.PullRequestPage.Files;
import dev.casebase.importer.github.PullRequestPage.Issue;
import dev.casebase.importer.github.PullRequestPage.IssueRepository;
import dev.casebase.importer.github.PullRequestPage.Issues;
import dev.casebase.importer.github.PullRequestPage.Label;
import dev.casebase.importer.github.PullRequestPage.Labels;
import dev.casebase.importer.github.PullRequestPage.PullRequest;
import org.junit.jupiter.api.Test;

class CaseMapperTest {

    static final Instant OPENED = Instant.parse("2026-01-01T10:00:00Z");
    static final Instant MERGED = Instant.parse("2026-01-05T10:00:00Z");

    final CaseMapper mapper = new CaseMapper();

    static PullRequest pr(int changedFiles, List<String> paths, Issue... issues) {
        return new PullRequest(7, "Fix login", "Closes #3\r\n<!-- checklist -->", MERGED, changedFiles,
            new Files(paths.stream().map(File::new).toList()), new Issues(List.of(issues)));
    }

    static Issue issue(String repo, String body) {
        return new Issue(3, "Login fails", body, OPENED, new IssueRepository(repo), new Labels(List.of(new Label("bug"))));
    }

    @Test
    void joinsTheIssueAndThePullRequest() {
        List<ImportedCase> cases = mapper.map("acme/shop", "java",
            pr(3, List.of("web/a.java", "web/b.java", "README.md"), issue("acme/shop", "<!-- template -->\n- [x] I searched\nBoom ![x](y)")));

        assertThat(cases).containsExactly(new ImportedCase("acme/shop#3", "shop", "web", List.of("java"), List.of("bug"),
            LocalDate.of(2026, 1, 5), "Login fails", "Boom", "Fix login\n\nCloses #3",
            List.of("web/a.java", "web/b.java", "README.md"), OPENED));
    }

    @Test
    void skipsWhatWouldNotTeachAnything() {
        assertThat(mapper.map("acme/shop", "java", pr(31, List.of("a"), issue("acme/shop", "x")))).isEmpty();
        assertThat(mapper.map("acme/shop", "java", pr(1, List.of(), issue("acme/shop", "x")))).isEmpty();
        assertThat(mapper.map("acme/shop", "java", pr(1, List.of("a"), issue("acme/shop", "<!-- only -->")))).isEmpty();
        assertThat(mapper.map("acme/shop", "java", pr(1, List.of("a"), issue("other/repo", "x")))).isEmpty();
    }
}
