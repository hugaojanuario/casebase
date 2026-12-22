package dev.casebase.knowledge.domain.coderepository.controller;

import java.net.URI;
import java.util.UUID;

import dev.casebase.commons.dto.PageDto;
import dev.casebase.commons.security.AdminOnly;
import dev.casebase.knowledge.domain.coderepository.CodeRepository;
import dev.casebase.knowledge.domain.coderepository.dtos.CodeRepositoryRequestDto;
import dev.casebase.knowledge.domain.coderepository.dtos.CodeRepositoryResponseDto;
import dev.casebase.knowledge.domain.coderepository.service.CodeRepositoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/repositories")
@Tag(name = "Repositories")
public class CodeRepositoryApiController {

    private final CodeRepositoryService service;

    public CodeRepositoryApiController(CodeRepositoryService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List repositories and the state of their last update")
    PageDto<CodeRepositoryResponseDto> list(@ParameterObject @PageableDefault(sort = "name") Pageable pageable) {
        return PageDto.of(service.list(pageable), CodeRepositoryResponseDto::new);
    }

    @AdminOnly
    @PostMapping
    @Operation(summary = "Register a repository; its code and Markdown files are read in the background")
    ResponseEntity<CodeRepositoryResponseDto> add(@Valid @RequestBody CodeRepositoryRequestDto dto) {
        CodeRepository r = service.add(dto);
        return ResponseEntity.created(URI.create("/repositories/" + r.getId())).body(new CodeRepositoryResponseDto(r));
    }

    @AdminOnly
    @PostMapping("/{id}/sync")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Update a repository now")
    CodeRepositoryResponseDto sync(@PathVariable UUID id) {
        return new CodeRepositoryResponseDto(service.sync(id));
    }

    @AdminOnly
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a repository with its code and documents")
    void remove(@PathVariable UUID id) {
        service.remove(id);
    }
}
