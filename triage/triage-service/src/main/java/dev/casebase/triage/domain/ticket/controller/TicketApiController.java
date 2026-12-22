package dev.casebase.triage.domain.ticket.controller;

import java.net.URI;
import java.util.UUID;

import dev.casebase.triage.domain.ticket.Ticket;
import dev.casebase.triage.domain.ticket.dtos.TicketRequestDto;
import dev.casebase.triage.domain.ticket.dtos.TicketResponseDto;
import dev.casebase.triage.domain.ticket.enums.TicketSource;
import dev.casebase.triage.domain.ticket.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tickets")
@Tag(name = "Tickets")
public class TicketApiController {

    private final TicketService service;

    public TicketApiController(TicketService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Save a ticket without triaging it; publish ticket.opened to triage it later")
    ResponseEntity<TicketResponseDto> save(@Valid @RequestBody TicketRequestDto dto,
            @RequestParam(defaultValue = "API") TicketSource source) {
        Ticket ticket = service.save(dto, source);
        return ResponseEntity.created(URI.create("/tickets/" + ticket.getId())).body(new TicketResponseDto(ticket));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a ticket")
    TicketResponseDto get(@PathVariable UUID id) {
        return new TicketResponseDto(service.get(id));
    }
}
