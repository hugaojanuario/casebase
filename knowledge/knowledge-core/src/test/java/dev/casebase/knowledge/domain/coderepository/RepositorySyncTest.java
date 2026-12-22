package dev.casebase.knowledge.domain.coderepository;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.CoreIntegrationTest;
import dev.casebase.knowledge.FakeEmbeddingClient;
import dev.casebase.knowledge.domain.codefile.dtos.CodeSearchResultDto;
import dev.casebase.knowledge.domain.codefile.service.CodeFileService;
import dev.casebase.knowledge.domain.coderepository.enums.SyncStatus;
import dev.casebase.knowledge.domain.coderepository.repository.CodeRepositoryRepository;
import dev.casebase.knowledge.domain.coderepository.service.CodeRepositoryService;
import dev.casebase.knowledge.domain.coderepository.service.RepositorySyncService;
import dev.casebase.knowledge.domain.document.repository.DocumentPath;
import dev.casebase.knowledge.domain.document.repository.DocumentRepository;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.service.CodeSearchService;
import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;

@CoreIntegrationTest
class RepositorySyncTest {

    @TempDir
    Path directory;
    @Autowired
    CodeRepositoryRepository repositories;
    @Autowired
    CodeRepositoryService service;
    @Autowired
    RepositorySyncService sync;
    @Autowired
    CodeSearchService search;
    @Autowired
    CodeFileService files;
    @Autowired
    DocumentRepository documents;
    @Autowired
    FakeEmbeddingClient embeddings;

    String name;

    @BeforeEach
    void setUp() {
        name = "acme/" + UUID.randomUUID();
    }

    void commit(String... pathsAndContents) throws Exception {
        try (Git git = Git.init().setDirectory(directory.toFile()).setInitialBranch("main").call()) {
            for (int i = 0; i < pathsAndContents.length; i += 2) {
                Path file = directory.resolve(pathsAndContents[i]);
                if (pathsAndContents[i + 1] == null) {
                    git.rm().addFilepattern(pathsAndContents[i]).call();
                } else {
                    Files.createDirectories(file.getParent());
                    Files.writeString(file, pathsAndContents[i + 1]);
                }
            }
            git.add().addFilepattern(".").call();
            git.commit().setMessage("x").setAuthor("t", "t@example.com").setCommitter("t", "t@example.com").setSign(false)
                .call();
        }
    }

    CodeRepository synced(String url, String branch) {
        UUID id = repositories.save(new CodeRepository(name, url, branch)).getId();
        return syncAgain(id);
    }

    CodeRepository syncAgain(UUID id) {
        sync.sync(id);
        return repositories.findById(id).orElseThrow();
    }

    List<String> found(String query) {
        return search.search(query, name, SearchMode.FULL_TEXT, 10).stream().map(CodeSearchResultDto::path).toList();
    }

    @Test
    void followsTheRepository() throws Exception {
        commit("src/ZebraExporter.java", "class ZebraExporter {}", "src/LionFilter.java", "class LionFilter {}",
            "docs/guide.md", "# Guide", "logo.png", "x");
        CodeRepository first = synced(directory.toUri().toString(), null);
        assertThat(first.getError()).isNull();
        assertThat(first.getStatus()).isEqualTo(SyncStatus.READY);
        assertThat(first.getCodeFiles()).isEqualTo(2);
        assertThat(first.getDocuments()).isEqualTo(1);
        assertThat(found("zebra exporter")).containsExactly("src/ZebraExporter.java");
        assertThat(files.read(name, "src/ZebraExporter.java", 1, 10).content()).isEqualTo("class ZebraExporter {}");
        assertThat(documents.findPaths(name)).extracting(DocumentPath::getPath).containsExactly("docs/guide.md");

        assertThat(syncAgain(first.getId()).getCommitId()).isEqualTo(first.getCommitId());

        commit("src/ZebraExporter.java", null, "docs/guide.md", null, "src/TigerJob.java", "class TigerJob {}");
        CodeRepository second = syncAgain(first.getId());
        assertThat(second.getCommitId()).isNotEqualTo(first.getCommitId());
        assertThat(found("zebra exporter")).isEmpty();
        assertThat(found("tiger job")).containsExactly("src/TigerJob.java");
        assertThat(documents.findPaths(name)).isEmpty();

        service.remove(first.getId());
        assertThat(found("tiger job")).isEmpty();
        assertThat(repositories.existsById(first.getId())).isFalse();
    }

    @Test
    void isFoundByTextWhileTheModelIsDown() throws Exception {
        commit("src/HeronJob.java", "class HeronJob {}");
        embeddings.down(true);
        CodeRepository failed = synced(directory.toUri().toString(), null);
        assertThat(failed.getStatus()).isEqualTo(SyncStatus.FAILED);
        assertThat(found("heron job")).containsExactly("src/HeronJob.java");

        embeddings.down(false);
        assertThat(syncAgain(failed.getId()).getStatus()).isEqualTo(SyncStatus.READY);
        assertThat(search.search("heron job", name, SearchMode.VECTOR, 5)).hasSize(1);
    }

    @AfterEach
    void restore() {
        embeddings.down(false);
    }

    @Test
    void showsWhyItFailed() throws Exception {
        commit("src/A.java", "class A {}");
        CodeRepository r = synced(directory.toUri().toString(), "missing");
        assertThat(r.getStatus()).isEqualTo(SyncStatus.FAILED);
        assertThat(r.getError()).isEqualTo("Branch not found: missing");
    }
}
