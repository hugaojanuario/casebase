package dev.casebase.knowledge.domain.codefile.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import dev.casebase.knowledge.domain.chunk.enums.SourceType;
import dev.casebase.knowledge.domain.chunk.repository.ChunkRepository;
import dev.casebase.knowledge.domain.codefile.CodeFile;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto.CodeFileDto;
import dev.casebase.knowledge.domain.codefile.repository.CodeFileRepository;
import dev.casebase.knowledge.infra.redaction.Redactor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CodeFileService {

    private final CodeFileRepository files;
    private final ChunkRepository chunks;
    private final Redactor redactor;

    public CodeFileService(CodeFileRepository files, ChunkRepository chunks, Redactor redactor) {
        this.files = files;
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
        return files.saveAll(existing.values());
    }

    @Transactional
    public void delete(String repo) {
        List<UUID> ids = files.findIds(repo);
        chunks.delete(SourceType.CODE_FILE, ids);
        files.deleteAllByIdInBatch(ids);
    }
}
