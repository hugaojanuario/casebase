package dev.casebase.triage.domain.evalrun;

import java.util.Map;

import dev.casebase.commons.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "eval_runs")
public class EvalRun extends BaseEntity {

    @Column(name = "dataset_version", nullable = false)
    private String datasetVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "config", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> config;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metrics", nullable = false, columnDefinition = "jsonb")
    private Map<String, Double> metrics;

    protected EvalRun() {
    }

    public EvalRun(String datasetVersion, Map<String, String> config, Map<String, Double> metrics) {
        this.datasetVersion = datasetVersion;
        this.config = config;
        this.metrics = metrics;
    }

    public String getDatasetVersion() {
        return datasetVersion;
    }

    public Map<String, String> getConfig() {
        return config;
    }

    public Map<String, Double> getMetrics() {
        return metrics;
    }
}
