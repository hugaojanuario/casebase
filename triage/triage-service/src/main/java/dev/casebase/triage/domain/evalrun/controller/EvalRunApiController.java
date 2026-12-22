package dev.casebase.triage.domain.evalrun.controller;

import dev.casebase.commons.dto.PageDto;
import dev.casebase.triage.domain.evalrun.dtos.EvalRunRequestDto;
import dev.casebase.triage.domain.evalrun.dtos.EvalRunResponseDto;
import dev.casebase.triage.domain.evalrun.service.EvalRunService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/eval-runs")
@Tag(name = "Evaluation")
public class EvalRunApiController {

    private final EvalRunService service;

    public EvalRunApiController(EvalRunService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Save the result of an evaluation; eval-runner calls this")
    EvalRunResponseDto save(@Valid @RequestBody EvalRunRequestDto dto) {
        return new EvalRunResponseDto(service.save(dto));
    }

    @GetMapping
    @Operation(summary = "List evaluation results")
    PageDto<EvalRunResponseDto> list(
            @ParameterObject @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageDto.of(service.list(pageable), EvalRunResponseDto::new);
    }
}
