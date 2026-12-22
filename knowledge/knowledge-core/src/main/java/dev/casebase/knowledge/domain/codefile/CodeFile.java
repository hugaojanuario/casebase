package dev.casebase.knowledge.domain.codefile;

import java.util.List;
import java.util.Map;

import dev.casebase.knowledge.domain.chunk.ChunkDraft;
import dev.casebase.knowledge.infra.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "code_files")
public class CodeFile extends BaseEntity {

    private static final int MAX_CHUNK_CHARS = 1500;

    @Column(name = "repo", nullable = false, updatable = false)
    private String repo;

    @Column(name = "path", nullable = false, updatable = false)
    private String path;

    @Column(name = "language", nullable = false)
    private String language;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "symbols", nullable = false, columnDefinition = "text[]")
    private List<String> symbols = List.of();

    @Column(name = "summary", columnDefinition = "text")
    private String summary;

    protected CodeFile() {
    }

    public CodeFile(String repo, String path) {
        this.repo = repo;
        this.path = path;
    }

    public void describe(String language, List<String> symbols, String summary) {
        this.language = language;
        this.symbols = List.copyOf(symbols);
        this.summary = summary;
    }

    /** Identifiers are also written word by word, so "invoice exporter" finds InvoiceExporter. */
    public ChunkDraft toChunk() {
        String text = path + "\n" + words(path) + "\n" + (summary == null ? "" : summary + "\n")
            + words(String.join(" ", symbols));
        return new ChunkDraft(getId(), text.length() > MAX_CHUNK_CHARS ? text.substring(0, MAX_CHUNK_CHARS) : text,
            Map.of("repo", repo));
    }

    static String words(String identifiers) {
        return identifiers.replaceAll("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])", " ")
            .replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }

    public String getRepo() {
        return repo;
    }

    public String getPath() {
        return path;
    }

    public String getLanguage() {
        return language;
    }

    public List<String> getSymbols() {
        return symbols;
    }

    public String getSummary() {
        return summary;
    }
}
