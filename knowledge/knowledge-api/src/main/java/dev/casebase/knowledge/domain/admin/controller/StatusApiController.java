package dev.casebase.knowledge.domain.admin.controller;

import dev.casebase.knowledge.domain.admin.dtos.StatusDto;
import dev.casebase.knowledge.domain.admin.service.StatusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/status")
@Tag(name = "Status")
public class StatusApiController {

    private final StatusService service;

    public StatusApiController(StatusService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "What is stored, what still waits for the index and how the server is configured")
    StatusDto status() {
        return service.status();
    }
}
