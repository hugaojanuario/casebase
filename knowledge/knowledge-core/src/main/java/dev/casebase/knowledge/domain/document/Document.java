package dev.casebase.knowledge.domain.document;

import dev.casebase.commons.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "documents")
public class Document extends BaseEntity {

    @Column(name = "repo", updatable = false)
    private String repo;

    @Column(name = "path", nullable = false, updatable = false)
    private String path;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "content", nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "registered_by")
    private String registeredBy;

    protected Document() {
    }

    public Document(String repo, String path) {
        this.repo = repo;
        this.path = path;
    }

    public void write(String title, String content, String registeredBy) {
        this.title = title;
        this.content = content;
        this.registeredBy = registeredBy;
    }

    public String getRepo() {
        return repo;
    }

    public String getPath() {
        return path;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getRegisteredBy() {
        return registeredBy;
    }
}
