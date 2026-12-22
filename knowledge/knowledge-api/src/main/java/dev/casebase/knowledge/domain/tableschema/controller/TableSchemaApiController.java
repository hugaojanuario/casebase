package dev.casebase.knowledge.domain.tableschema.controller;

import java.util.List;

import dev.casebase.knowledge.domain.tableschema.dtos.TableSchemaRequestDto;
import dev.casebase.knowledge.domain.tableschema.dtos.TableSchemaResponseDto;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.knowledge.domain.tableschema.service.TableSchemaService;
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
@RequestMapping("/table-schemas")
@Tag(name = "Table schemas")
public class TableSchemaApiController {

    private final TableSchemaService service;

    public TableSchemaApiController(TableSchemaService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List table schemas")
    PageDto<TableSchemaResponseDto> list(@RequestParam(required = false) DatabaseKind databaseKind,
            @ParameterObject @PageableDefault(sort = "tableName") Pageable pageable) {
        return PageDto.of(service.list(databaseKind, pageable), TableSchemaResponseDto::new);
    }

    @GetMapping("/{database}/{table}")
    @Operation(summary = "Find a table by database kind or owner")
    List<TableSchemaResponseDto> find(@PathVariable String database, @PathVariable String table) {
        return service.find(database, table).stream().map(TableSchemaResponseDto::new).toList();
    }

    @PutMapping
    @Operation(summary = "Register or replace a table schema")
    TableSchemaResponseDto register(@Valid @RequestBody TableSchemaRequestDto dto) {
        return new TableSchemaResponseDto(service.register(dto));
    }
}
