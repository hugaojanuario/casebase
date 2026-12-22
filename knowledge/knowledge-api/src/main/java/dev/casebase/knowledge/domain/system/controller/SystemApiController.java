package dev.casebase.knowledge.domain.system.controller;

import java.net.URI;
import java.util.UUID;

import dev.casebase.knowledge.domain.system.SupportSystem;
import dev.casebase.knowledge.domain.system.dtos.SystemRequestDto;
import dev.casebase.knowledge.domain.system.dtos.SystemResponseDto;
import dev.casebase.knowledge.domain.system.service.SupportSystemService;
import dev.casebase.knowledge.infra.util.PageDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/systems")
@Tag(name = "Systems")
public class SystemApiController {

    private final SupportSystemService service;

    public SystemApiController(SupportSystemService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List systems")
    PageDto<SystemResponseDto> list(@ParameterObject @PageableDefault(sort = "name") Pageable pageable) {
        return PageDto.of(service.list(pageable), SystemResponseDto::new);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a system")
    SystemResponseDto get(@PathVariable UUID id) {
        return new SystemResponseDto(service.get(id));
    }

    @PostMapping
    @Operation(summary = "Create a system")
    ResponseEntity<SystemResponseDto> create(@Valid @RequestBody SystemRequestDto dto) {
        SupportSystem s = service.create(dto);
        return ResponseEntity.created(URI.create("/systems/" + s.getId())).body(new SystemResponseDto(s));
    }
}
