package dev.casebase.triage.domain.triage.service;

import java.util.List;

/** What the model answers. Files are numbers of the candidate list, so it cannot invent a path. */
public record Diagnosis(String probableCause, List<Integer> suspectFiles, Double confidence) {
}
