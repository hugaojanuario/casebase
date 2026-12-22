package dev.casebase.knowledge.domain.supportcase;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import dev.casebase.knowledge.domain.module.SystemModule;
import dev.casebase.knowledge.domain.supportcase.enums.CaseSource;
import dev.casebase.knowledge.domain.supportcase.enums.CaseStatus;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.commons.entity.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "cases")
public class SupportCase extends BaseEntity {

    @Column(name = "external_ref", updatable = false)
    private String externalRef;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "symptom", nullable = false, columnDefinition = "text")
    private String symptom;

    @Column(name = "root_cause", columnDefinition = "text")
    private String rootCause;

    @Column(name = "solution", nullable = false, columnDefinition = "text")
    private String solution;

    @Column(name = "lessons", columnDefinition = "text")
    private String lessons;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "stack", nullable = false, columnDefinition = "text[]")
    private List<String> stack = List.of();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id")
    private SystemModule module;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "tags", nullable = false, columnDefinition = "text[]")
    private List<String> tags = List.of();

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "files_changed", nullable = false, columnDefinition = "text[]")
    private List<String> filesChanged = List.of();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CaseStatus status = CaseStatus.REGISTERED;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false)
    private CaseSource source;

    @Column(name = "storage_key")
    private String storageKey;

    @Column(name = "resolved_at")
    private LocalDate resolvedAt;

    @Column(name = "registered_by")
    private String registeredBy;

    @OneToMany(mappedBy = "supportCase", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CaseQuery> queries = new ArrayList<>();

    protected SupportCase() {
    }

    public SupportCase(String externalRef, CaseSource source) {
        this.externalRef = externalRef;
        this.source = source;
    }

    /** Every content change sends the case back to REGISTERED: what was indexed no longer matches it. */
    public void describe(String title, String symptom, String rootCause, String solution, String lessons) {
        this.title = title;
        this.symptom = symptom;
        this.rootCause = rootCause;
        this.solution = solution;
        this.lessons = lessons;
        this.status = CaseStatus.REGISTERED;
    }

    public void classify(SystemModule module, List<Stack> stack, List<String> tags, List<String> filesChanged,
            LocalDate resolvedAt) {
        this.module = module;
        this.stack = Stack.names(stack);
        this.tags = List.copyOf(tags);
        this.filesChanged = List.copyOf(filesChanged);
        this.resolvedAt = resolvedAt;
    }

    public void clearQueries() {
        queries.clear();
    }

    public void addQuery(DatabaseKind dialect, String sql, String description) {
        queries.add(new CaseQuery(this, dialect, sql, description));
    }

    public void storedAt(String storageKey) {
        this.storageKey = storageKey;
    }

    /** Whoever wrote the current version, which is not always who created the case. */
    public void registeredBy(String name) {
        this.registeredBy = name;
    }

    public String getRegisteredBy() {
        return registeredBy;
    }

    public String getExternalRef() {
        return externalRef;
    }

    public String getTitle() {
        return title;
    }

    public String getSymptom() {
        return symptom;
    }

    public String getRootCause() {
        return rootCause;
    }

    public String getSolution() {
        return solution;
    }

    public String getLessons() {
        return lessons;
    }

    public List<Stack> getStack() {
        return Stack.parse(stack);
    }

    public SystemModule getModule() {
        return module;
    }

    public List<String> getTags() {
        return tags;
    }

    public List<String> getFilesChanged() {
        return filesChanged;
    }

    public CaseStatus getStatus() {
        return status;
    }

    public CaseSource getSource() {
        return source;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public LocalDate getResolvedAt() {
        return resolvedAt;
    }

    public List<CaseQuery> getQueries() {
        return queries;
    }
}
