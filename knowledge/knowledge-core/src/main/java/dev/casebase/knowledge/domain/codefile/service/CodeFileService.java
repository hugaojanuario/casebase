package dev.casebase.knowledge.domain.codefile.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import dev.casebase.knowledge.domain.chunk.enums.SourceType;
import dev.casebase.knowledge.domain.chunk.repository.ChunkRepository;
import dev.casebase.knowledge.domain.codefile.CodeFile;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto.CodeFileDto;
import dev.casebase.knowledge.domain.codefile.dtos.CodeContentDto;
import dev.casebase.knowledge.domain.codefile.repository.CodeContentRepository;
import dev.casebase.knowledge.domain.codefile.repository.CodeFilePath;
import dev.casebase.knowledge.domain.codefile.repository.CodeFileRepository;
import dev.casebase.commons.exception.NotFoundException;
import dev.casebase.commons.redaction.Redactor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CodeFileService {

    private final CodeFileRepository files;
    private final CodeContentRepository contents;
    private final ChunkRepository chunks;
    private final Redactor redactor;

    public CodeFileService(CodeFileRepository files, CodeContentRepository contents, ChunkRepository chunks,
            Redactor redactor) {
        this.files = files;
        this.contents = contents;
        this.chunks = chunks;
        this.redactor = redactor;
    }

    @Transactional
    public List<CodeFile> save(CodeFileBatchDto batch) {
        Map<String, CodeFile> existing = files
            .findByRepoAndPathIn(batch.repo(), batch.files().stream().map(CodeFileDto::path).toList()).stream()
            .collect(Collectors.toMap(CodeFile::getPath, Function.identity()));
        for (CodeFileDto dto : batch.files()) {
            existing.computeIfAbsent(dto.path(), path -> new CodeFile(batch.repo(), path))
                .describe(dto.language(), dto.symbols() == null ? List.of() : dto.symbols(),
                    redactor.redact(dto.summary()));
        }
        List<CodeFile> saved = files.saveAllAndFlush(existing.values());
        Map<String, UUID> ids = saved.stream().collect(Collectors.toMap(CodeFile::getPath, CodeFile::getId));
        batch.files().stream().filter(f -> f.content() != null)
            .forEach(f -> contents.save(ids.get(f.path()), redactor.redact(f.content())));
        return saved;
    }

    @Transactional(readOnly = true)
    public CodeContentDto read(String repo, String path, int firstLine, int maxLines) {
        String content = contents.find(repo, path)
            .orElseThrow(() -> new NotFoundException("Source of the file", repo + "/" + path));
        List<String> lines = content.lines().toList();
        int from = Math.clamp(firstLine, 1, Math.max(1, lines.size()));
        int to = Math.min(lines.size(), from + maxLines - 1);
        return new CodeContentDto(repo, path, from, to, lines.size(), String.join("\n", lines.subList(from - 1, to)));
    }

    /** Removes what no longer exists in the repository. */
    @Transactional
    public void keepOnly(String repo, Set<String> paths) {
        List<UUID> gone = files.findPaths(repo).stream().filter(f -> !paths.contains(f.getPath()))
            .map(CodeFilePath::getId).toList();
        chunks.delete(SourceType.CODE_FILE, gone);
        files.deleteAllByIdInBatch(gone);
    }

    @Transactional
    public void delete(String repo) {
        List<UUID> ids = files.findIds(repo);
        chunks.delete(SourceType.CODE_FILE, ids);
        files.deleteAllByIdInBatch(ids);
    }
}
