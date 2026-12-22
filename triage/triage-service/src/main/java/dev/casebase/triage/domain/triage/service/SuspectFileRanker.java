package dev.casebase.triage.domain.triage.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import dev.casebase.triage.domain.triage.SuspectFile;
import dev.casebase.triage.infra.knowledge.CaseHit;
import dev.casebase.triage.infra.knowledge.CodeHit;
import org.springframework.stereotype.Component;

/** A file scores for each similar case that changed it and for matching the ticket in the code map. */
@Component
public class SuspectFileRanker {

    private static final double RANK_OFFSET = 10;
    private static final int MAX_REASONS = 3;

    public List<SuspectFile> rank(List<CaseHit> cases, List<CodeHit> code, int limit) {
        Map<String, Double> scores = new LinkedHashMap<>();
        Map<String, List<String>> reasons = new LinkedHashMap<>();
        for (int i = 0; i < cases.size(); i++) {
            CaseHit c = cases.get(i);
            for (String path : c.filesChanged()) {
                scores.merge(path, 1 / (RANK_OFFSET + i), Double::sum);
                reasons.computeIfAbsent(path, p -> new ArrayList<>()).add(c.externalRef() == null ? c.title() : c.externalRef());
            }
        }
        for (int i = 0; i < code.size(); i++) {
            scores.merge(code.get(i).path(), 1 / (RANK_OFFSET + i), Double::sum);
        }
        return scores.entrySet().stream()
            .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
            .limit(limit).map(e -> new SuspectFile(e.getKey(), reason(reasons.get(e.getKey())))).toList();
    }

    private static String reason(List<String> cases) {
        return cases == null ? "matches the ticket in the code map"
            : cases.stream().limit(MAX_REASONS).collect(Collectors.joining(", ", "changed in ", ""));
    }
}
