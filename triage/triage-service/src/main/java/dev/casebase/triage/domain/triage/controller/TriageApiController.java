package dev.casebase.triage.domain.triage.controller;

import java.net.URI;
import java.util.UUID;

import dev.casebase.commons.dto.PageDto;
import dev.casebase.triage.domain.ticket.dtos.TicketRequestDto;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.triage.Triage;
import dev.casebase.triage.domain.triage.dtos.TriageResponseDto;
import dev.casebase.triage.domain.triage.service.TriageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/triages")
@Tag(name = "Triages")
public class TriageApiController {

    private final TriageService service;

    public TriageApiController(TriageService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Triage a ticket and wait for the result")
    ResponseEntity<TriageResponseDto> triage(@Valid @RequestBody TicketRequestDto dto) {
        Triage triage = service.triage(dto, TicketSource.API);
        return ResponseEntity.created(URI.create("/triages/" + triage.getId())).body(new TriageResponseDto(triage));
    }

    @GetMapping
    @Operation(summary = "List triages, optionally of one ticket")
    PageDto<TriageResponseDto> list(@RequestParam(required = false) UUID ticketId,
            @ParameterObject @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageDto.of(service.list(ticketId, pageable), TriageResponseDto::new);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a triage")
    TriageResponseDto get(@PathVariable UUID id) {
        return new TriageResponseDto(service.get(id));
    }
}
