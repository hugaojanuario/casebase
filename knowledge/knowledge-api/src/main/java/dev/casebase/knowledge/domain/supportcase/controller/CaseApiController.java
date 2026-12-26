package dev.casebase.knowledge.domain.supportcase.controller;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.search.dtos.CaseSearchResultDto;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.service.CaseSearchService;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseResponseDto;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseSummaryDto;
import dev.casebase.knowledge.domain.supportcase.enums.CaseSource;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.domain.supportcase.service.SupportCaseService;
import dev.casebase.commons.dto.PageDto;
import dev.casebase.commons.security.AdminOnly;
import dev.casebase.knowledge.infra.text.TextDecoder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/cases")
@Tag(name = "Cases")
public class CaseApiController {

    private final SupportCaseService service;
    private final CaseSearchService search;

    public CaseApiController(SupportCaseService service, CaseSearchService search) {
        this.service = service;
        this.search = search;
    }

    @GetMapping
    @Operation(summary = "List cases, optionally of one module")
    PageDto<CaseSummaryDto> list(@RequestParam(required = false) UUID moduleId,
            @ParameterObject @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageDto.of(service.list(moduleId, pageable), CaseSummaryDto::new);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a case")
    CaseResponseDto get(@PathVariable UUID id) {
        return new CaseResponseDto(service.get(id));
    }

    @GetMapping("/search")
    @Operation(summary = "Search similar cases")
    List<CaseSearchResultDto> search(@RequestParam @NotBlank String q, @RequestParam(required = false) String stack,
            @RequestParam(defaultValue = "HYBRID") SearchMode mode,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit) {
        return search.search(q, Stack.from(stack), mode, limit);
    }

    @PostMapping
    @Operation(summary = "Register a case; the same externalRef updates it")
    ResponseEntity<CaseResponseDto> register(@Valid @RequestBody CaseRequestDto dto,
            @RequestParam(defaultValue = "MANUAL") CaseSource source) {
        return created(service.register(dto, source));
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Import a case from a Markdown file")
    ResponseEntity<CaseResponseDto> importFile(@RequestParam MultipartFile file) throws IOException {
        return created(service.importMarkdown(new String(file.getBytes(), StandardCharsets.UTF_8)));
    }

    @PostMapping(path = "/import", consumes = {"text/markdown", MediaType.TEXT_PLAIN_VALUE})
    @Operation(summary = "Import a case from Markdown text")
    ResponseEntity<CaseResponseDto> importText(@RequestBody byte[] markdown) {
        return created(service.importMarkdown(new String(markdown, StandardCharsets.UTF_8)));
    }

    @PostMapping(path = "/import-notes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Import notes written in any format; the same path updates the case")
    ResponseEntity<CaseResponseDto> importNotes(@RequestParam MultipartFile file, @RequestParam @NotBlank @Size(max = 1000) String path)
            throws IOException {
        return created(service.importNotes(TextDecoder.decode(file.getBytes()), path));
    }

    @AdminOnly
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a case")
    void delete(@PathVariable UUID id) {
        service.delete(id);
    }

    private static ResponseEntity<CaseResponseDto> created(SupportCase c) {
        return ResponseEntity.created(URI.create("/cases/" + c.getId())).body(new CaseResponseDto(c));
    }
}
