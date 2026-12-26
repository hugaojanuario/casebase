package dev.casebase.knowledge.domain.document.controller;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import dev.casebase.commons.dto.PageDto;
import dev.casebase.commons.security.AdminOnly;
import dev.casebase.knowledge.domain.document.dtos.DocumentResponseDto;
import dev.casebase.knowledge.domain.document.dtos.DocumentSearchResultDto;
import dev.casebase.knowledge.domain.document.dtos.DocumentSummaryDto;
import dev.casebase.knowledge.domain.document.service.DocumentService;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.service.DocumentSearchService;
import dev.casebase.knowledge.infra.text.TextDecoder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/documents")
@Tag(name = "Documents")
public class DocumentApiController {

    private final DocumentService service;
    private final DocumentSearchService search;

    public DocumentApiController(DocumentService service, DocumentSearchService search) {
        this.service = service;
        this.search = search;
    }

    @GetMapping
    @Operation(summary = "List documents")
    PageDto<DocumentSummaryDto> list(@ParameterObject
            @PageableDefault(sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageDto.of(service.list(pageable), DocumentSummaryDto::new);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a document")
    DocumentResponseDto get(@PathVariable UUID id) {
        return new DocumentResponseDto(service.get(id));
    }

    @GetMapping("/search")
    @Operation(summary = "Search documents")
    List<DocumentSearchResultDto> search(@RequestParam @NotBlank String q,
            @RequestParam(defaultValue = "HYBRID") SearchMode mode,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit) {
        return search.search(q, mode, limit);
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Save a Markdown file; the same path replaces it")
    DocumentSummaryDto importFile(@RequestParam MultipartFile file, @RequestParam @NotBlank @Size(max = 1000) String path)
            throws IOException {
        return new DocumentSummaryDto(service.register(path, TextDecoder.decode(file.getBytes())));
    }

    @AdminOnly
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a document")
    void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
