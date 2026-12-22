package dev.casebase.knowledge.domain.codefile.controller;

import java.util.List;

import dev.casebase.knowledge.domain.chunk.service.IndexingService;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto;
import dev.casebase.knowledge.domain.codefile.dtos.CodeSearchResultDto;
import dev.casebase.knowledge.domain.codefile.service.CodeFileService;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.service.CodeSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/code-files")
@Tag(name = "Code map")
public class CodeFileApiController {

    private final CodeFileService service;
    private final IndexingService indexing;
    private final CodeSearchService search;

    public CodeFileApiController(CodeFileService service, IndexingService indexing, CodeSearchService search) {
        this.service = service;
        this.indexing = indexing;
        this.search = search;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Save a batch of files of a repository")
    void save(@Valid @RequestBody CodeFileBatchDto batch) {
        indexing.indexCodeFiles(service.save(batch));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a repository from the code map")
    void delete(@RequestParam @NotBlank String repo) {
        service.delete(repo);
    }

    @GetMapping("/search")
    @Operation(summary = "Find the files most related to a description")
    List<CodeSearchResultDto> search(@RequestParam @NotBlank String q, @RequestParam(required = false) String repo,
            @RequestParam(defaultValue = "HYBRID") SearchMode mode,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int limit) {
        return search.search(q, repo, mode, limit);
    }
}
