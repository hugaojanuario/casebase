package dev.casebase.knowledge.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalStorageServiceTest {

    @TempDir
    Path root;

    @Test
    void savesReadsAndDeletes() {
        StorageService storage = new LocalStorageService(root);
        storage.save("cases/1.md", "content".getBytes(StandardCharsets.UTF_8), "text/markdown");

        assertThat(storage.read("cases/1.md")).asString().isEqualTo("content");
        storage.delete("cases/1.md");
        assertThat(root.resolve("cases/1.md")).doesNotExist();
    }

    @Test
    void rejectsKeysOutsideTheRoot() {
        StorageService storage = new LocalStorageService(root);
        assertThatThrownBy(() -> storage.save("../escape.md", new byte[0], "text/markdown"))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
