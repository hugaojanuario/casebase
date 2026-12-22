package dev.casebase.triage.domain.triage;

import java.math.BigDecimal;
import java.util.List;

import dev.casebase.commons.entity.BaseEntity;
import dev.casebase.triage.domain.ticket.Ticket;
import dev.casebase.triage.domain.triage.enums.Stack;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "triages")
public class Triage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false, updatable = false)
    private Ticket ticket;

    @Enumerated(EnumType.STRING)
    @Column(name = "predicted_stack")
    private Stack predictedStack;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "similar_cases", nullable = false, columnDefinition = "jsonb")
    private List<SimilarCase> similarCases;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "suspect_files", nullable = false, columnDefinition = "jsonb")
    private List<SuspectFile> suspectFiles;

    @Column(name = "probable_cause", columnDefinition = "text")
    private String probableCause;

    @Column(name = "confidence")
    private BigDecimal confidence;

    @Column(name = "degraded", nullable = false)
    private boolean degraded;

    @Column(name = "cached", nullable = false)
    private boolean cached;

    @Column(name = "model")
    private String model;

    @Column(name = "prompt_version")
    private String promptVersion;

    @Column(name = "input_tokens", nullable = false)
    private int inputTokens;

    @Column(name = "output_tokens", nullable = false)
    private int outputTokens;

    @Column(name = "latency_ms", nullable = false)
    private long latencyMs;

    @Column(name = "cost_usd", nullable = false)
    private BigDecimal costUsd;

    protected Triage() {
    }

    public Triage(Ticket ticket, TriageResult result) {
        this.ticket = ticket;
        this.predictedStack = result.stack();
        this.similarCases = result.similarCases();
        this.suspectFiles = result.suspectFiles();
        this.probableCause = result.probableCause();
        this.confidence = result.confidence();
        this.degraded = result.degraded();
        this.cached = result.cached();
        this.model = result.model();
        this.promptVersion = result.promptVersion();
        this.inputTokens = result.inputTokens();
        this.outputTokens = result.outputTokens();
        this.latencyMs = result.latencyMs();
        this.costUsd = result.costUsd();
    }

    public Ticket getTicket() {
        return ticket;
    }

    public Stack getPredictedStack() {
        return predictedStack;
    }

    public List<SimilarCase> getSimilarCases() {
        return similarCases;
    }

    public List<SuspectFile> getSuspectFiles() {
        return suspectFiles;
    }

    public String getProbableCause() {
        return probableCause;
    }

    public BigDecimal getConfidence() {
        return confidence;
    }

    public boolean isDegraded() {
        return degraded;
    }

    public boolean isCached() {
        return cached;
    }

    public String getModel() {
        return model;
    }

    public String getPromptVersion() {
        return promptVersion;
    }

    public int getInputTokens() {
        return inputTokens;
    }

    public int getOutputTokens() {
        return outputTokens;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public BigDecimal getCostUsd() {
        return costUsd;
    }
}
