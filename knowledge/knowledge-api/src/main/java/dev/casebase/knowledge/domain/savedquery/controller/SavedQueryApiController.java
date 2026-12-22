package dev.casebase.knowledge.domain.savedquery.controller;

import java.util.List;

import dev.casebase.knowledge.domain.savedquery.dtos.SavedQueryRequestDto;
import dev.casebase.knowledge.domain.savedquery.dtos.SavedQueryResponseDto;
import dev.casebase.knowledge.domain.savedquery.service.SavedQueryService;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.knowledge.infra.util.PageDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/saved-queries")
@Tag(name = "Saved queries")
public class SavedQueryApiController {

    private final SavedQueryService service;

    public SavedQueryApiController(SavedQueryService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List saved queries")
    PageDto<SavedQueryResponseDto> list(@ParameterObject @PageableDefault(sort = "title") Pageable pageable) {
        return PageDto.of(service.list(pageable), SavedQueryResponseDto::new);
    }

    @GetMapping("/search")
    @Operation(summary = "Search saved queries")
    List<SavedQueryResponseDto> search(@RequestParam @NotBlank String q,
            @RequestParam(required = false) DatabaseKind dialect,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit) {
        return service.search(q, dialect, limit).stream().map(SavedQueryResponseDto::new).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Save a query")
    SavedQueryResponseDto save(@Valid @RequestBody SavedQueryRequestDto dto) {
        return new SavedQueryResponseDto(service.save(dto));
    }
}
