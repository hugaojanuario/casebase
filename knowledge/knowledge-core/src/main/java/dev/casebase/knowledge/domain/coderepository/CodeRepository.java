package dev.casebase.knowledge.domain.coderepository;

import java.time.OffsetDateTime;

import dev.casebase.commons.entity.BaseEntity;
import dev.casebase.knowledge.domain.coderepository.enums.SyncStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "repositories")
public class CodeRepository extends BaseEntity {

    private static final int MAX_ERROR = 500;

    @Column(name = "name", nullable = false, updatable = false)
    private String name;

    @Column(name = "url", nullable = false, updatable = false)
    private String url;

    @Column(name = "branch", updatable = false)
    private String branch;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SyncStatus status = SyncStatus.QUEUED;

    @Column(name = "error")
    private String error;

    @Column(name = "commit_id")
    private String commitId;

    @Column(name = "code_files", nullable = false)
    private int codeFiles;

    @Column(name = "documents", nullable = false)
    private int documents;

    @Column(name = "synced_at")
    private OffsetDateTime syncedAt;

    protected CodeRepository() {
    }

    public CodeRepository(String name, String url, String branch) {
        this.name = name;
        this.url = url;
        this.branch = branch;
    }

    public void queue() {
        this.status = SyncStatus.QUEUED;
    }

    public void start() {
        this.status = SyncStatus.SYNCING;
    }

    public void finish(String commitId, int codeFiles, int documents) {
        this.status = SyncStatus.READY;
        this.error = null;
        this.commitId = commitId;
        this.codeFiles = codeFiles;
        this.documents = documents;
        this.syncedAt = OffsetDateTime.now();
    }

    public void fail(String error) {
        this.status = SyncStatus.FAILED;
        this.error = error.length() > MAX_ERROR ? error.substring(0, MAX_ERROR) : error;
    }

    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public String getBranch() {
        return branch;
    }

    public SyncStatus getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getCommitId() {
        return commitId;
    }

    public int getCodeFiles() {
        return codeFiles;
    }

    public int getDocuments() {
        return documents;
    }

    public OffsetDateTime getSyncedAt() {
        return syncedAt;
    }
}
