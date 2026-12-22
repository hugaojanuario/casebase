package dev.casebase.knowledge.domain.module.controller;

import java.util.UUID;

import dev.casebase.knowledge.domain.module.dtos.ModuleRequestDto;
import dev.casebase.knowledge.domain.module.dtos.ModuleResponseDto;
import dev.casebase.knowledge.domain.module.service.SystemModuleService;
import dev.casebase.knowledge.infra.util.PageDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/modules")
@Tag(name = "Modules")
public class ModuleApiController {

    private final SystemModuleService service;

    public ModuleApiController(SystemModuleService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List modules, optionally of one system")
    PageDto<ModuleResponseDto> list(@RequestParam(required = false) UUID systemId,
            @ParameterObject @PageableDefault(sort = "name") Pageable pageable) {
        return PageDto.of(service.list(systemId, pageable), ModuleResponseDto::new);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a module")
    ModuleResponseDto get(@PathVariable UUID id) {
        return new ModuleResponseDto(service.get(id));
    }

    @PutMapping
    @Operation(summary = "Register a module, creating its system when needed")
    ModuleResponseDto register(@Valid @RequestBody ModuleRequestDto dto) {
        return new ModuleResponseDto(service.register(dto));
    }
}
