package dev.casebase.triage.domain.triage.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.casebase.triage.domain.triage.SimilarCase;
import dev.casebase.triage.domain.triage.SuspectFile;
import dev.casebase.triage.domain.triage.TriageResult;
import dev.casebase.triage.domain.triage.dtos.TicketContextDto;
import dev.casebase.triage.domain.triage.enums.Stack;
import dev.casebase.triage.infra.knowledge.CaseDetail;
import dev.casebase.triage.infra.knowledge.CaseHit;
import dev.casebase.triage.infra.knowledge.CodeHit;
import dev.casebase.triage.infra.knowledge.KnowledgeClient;
import dev.casebase.triage.infra.knowledge.KnowledgeUnavailableException;
import dev.casebase.triage.infra.llm.LlmAnswer;
import dev.casebase.triage.infra.llm.LlmClient;
import dev.casebase.triage.infra.llm.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class TriagePipeline {

    private static final Logger log = LoggerFactory.getLogger(TriagePipeline.class);
    private static final int NEIGHBORS = 10;
    private static final int SIMILAR_CASES = 5;
    private static final int CASES_IN_PROMPT = 3;
    private static final int CANDIDATE_FILES = 15;
    private static final int SUSPECT_FILES = 5;
    private static final int CONTEXT_FILES = 10;

    private final KnowledgeClient knowledge;
    private final StackClassifier classifier;
    private final SuspectFileRanker ranker;
    private final PromptBuilder prompts;
    private final LlmClient llm;
    private final LlmProperties llmProperties;

    public TriagePipeline(KnowledgeClient knowledge, StackClassifier classifier, SuspectFileRanker ranker,
            PromptBuilder prompts, LlmClient llm, LlmProperties llmProperties) {
        this.knowledge = knowledge;
        this.classifier = classifier;
        this.ranker = ranker;
        this.prompts = prompts;
        this.llm = llm;
        this.llmProperties = llmProperties;
    }

    /** What an assistant that reasons on its own needs: the evidence, without asking the model of this server. */
    public TicketContextDto evidence(String ticket, String repo) {
        Context context = context(ticket, repo);
        List<SimilarCase> others = similar(context.cases().stream().skip(context.details().size()).toList());
        return new TicketContextDto(context.stack(), context.details(), others,
            context.files().stream().limit(CONTEXT_FILES).toList());
    }

    private record Context(Stack stack, List<CaseHit> cases, List<CaseDetail> details, List<SuspectFile> files) {
    }

    public TriageResult run(String ticket, String repo) {
        long start = System.nanoTime();
        Context context = context(ticket, repo);
        LlmAnswer<Diagnosis> answer = diagnose(ticket, context);
        List<SimilarCase> similar = similar(context.cases());
        if (answer == null) {
            return new TriageResult(context.stack(), similar, top(context.files(), List.of()), null, null, true, false,
                llm.model(), prompts.version(), 0, 0, millisSince(start), BigDecimal.ZERO);
        }
        Diagnosis d = answer.content();
        return new TriageResult(context.stack(), similar, top(context.files(), d.suspectFiles()), d.probableCause(),
            confidence(d.confidence()), false, answer.cached(), llm.model(), prompts.version(), answer.inputTokens(),
            answer.outputTokens(), millisSince(start),
            llmProperties.cost(llm.model(), answer.inputTokens(), answer.outputTokens()));
    }

    private Context context(String ticket, String repo) {
        try {
            List<CaseHit> neighbors = knowledge.searchCases(ticket, NEIGHBORS);
            Stack stack = classifier.classify(ticket, neighbors);
            List<CaseHit> cases = neighbors.stream().filter(c -> stack == null || c.stack().contains(stack.name()))
                .limit(SIMILAR_CASES).toList();
            List<CodeHit> code = knowledge.searchCode(ticket, repo, NEIGHBORS);
            List<CaseDetail> details = cases.stream().limit(CASES_IN_PROMPT).map(c -> knowledge.getCase(c.id())).toList();
            return new Context(stack, cases, details, ranker.rank(cases, code, CANDIDATE_FILES));
        } catch (RuntimeException e) {
            throw new KnowledgeUnavailableException(e);
        }
    }

    private static List<SimilarCase> similar(List<CaseHit> cases) {
        return cases.stream().map(c -> new SimilarCase(c.id(), c.externalRef(), c.title(), c.score())).toList();
    }

    /** Null when the model is off or failing: the search results are still worth returning. */
    private LlmAnswer<Diagnosis> diagnose(String ticket, Context context) {
        if (!llm.enabled()) {
            return null;
        }
        try {
            return llm.ask(prompts.build(ticket, context.details(), context.files()), Diagnosis.class);
        } catch (RuntimeException e) {
            log.warn("Triage without the language model: {}", e.toString());
            return null;
        }
    }

    /** The choices of the model come first, then the ranking completes the list. */
    static List<SuspectFile> top(List<SuspectFile> candidates, List<Integer> chosen) {
        Set<SuspectFile> files = new LinkedHashSet<>();
        if (chosen != null) {
            chosen.stream().filter(n -> n != null && n >= 1 && n <= candidates.size())
                .forEach(n -> files.add(candidates.get(n - 1)));
        }
        files.addAll(candidates);
        return new ArrayList<>(files).subList(0, Math.min(SUSPECT_FILES, files.size()));
    }

    private static BigDecimal confidence(Double value) {
        return value == null || value.isNaN() ? null
            : BigDecimal.valueOf(Math.clamp(value, 0.0, 1.0)).setScale(3, RoundingMode.HALF_UP);
    }

    private static long millisSince(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
