package dev.casebase.importer.github;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import dev.casebase.importer.github.PullRequestPage.Issue;
import dev.casebase.importer.github.PullRequestPage.Label;
import dev.casebase.importer.github.PullRequestPage.PullRequest;
import org.springframework.stereotype.Component;

/** Closed issue plus the pull request that closed it: the issue is the symptom, the pull request is the solution. */
@Component
public class CaseMapper {

    static final int MAX_FILES = 30;
    static final int MAX_TEXT = 6000;

    public List<ImportedCase> map(String repo, String stack, PullRequest pr) {
        List<String> files = GithubClient.paths(pr);
        if (files.isEmpty() || pr.changedFiles() > MAX_FILES || pr.closingIssuesReferences() == null) {
            return List.of();
        }
        List<ImportedCase> cases = new ArrayList<>();
        for (Issue issue : pr.closingIssuesReferences().nodes()) {
            String symptom = clean(issue.body());
            if (symptom.isEmpty() || !repo.equalsIgnoreCase(issue.repository().nameWithOwner())) {
                continue;
            }
            cases.add(new ImportedCase(repo + "#" + issue.number(), repo.substring(repo.indexOf('/') + 1), module(files),
                List.of(stack), issue.labels().nodes().stream().map(Label::name).toList(),
                pr.mergedAt().atZone(ZoneOffset.UTC).toLocalDate(), limit(issue.title(), 500), symptom,
                (pr.title() + "\n\n" + clean(pr.body())).strip(), files, issue.createdAt()));
        }
        return cases;
    }

    static String clean(String markdown) {
        if (markdown == null) {
            return "";
        }
        String text = markdown.replace("\r\n", "\n").replaceAll("(?s)<!--.*?-->", "")
            .replaceAll("(?m)^\\s*[-*] \\[[ xX]].*$|^_No response_$", "")
            .replaceAll("!\\[[^]]*]\\([^)]*\\)", "").replaceAll("(?i)<img[^>]*>", "").replaceAll("\n{3,}", "\n\n").strip();
        return limit(text, MAX_TEXT);
    }

    private static String module(List<String> files) {
        return files.stream().map(f -> f.contains("/") ? f.substring(0, f.indexOf('/')) : "root")
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting())).entrySet().stream()
            .max(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry.comparingByKey(Comparator.reverseOrder())))
            .map(Map.Entry::getKey).orElse("root");
    }

    private static String limit(String text, int max) {
        return text.length() > max ? text.substring(0, max) : text;
    }
}
