package dev.casebase.triage.domain.status.controller;

import dev.casebase.triage.domain.status.dtos.TriageStatusDto;
import dev.casebase.triage.domain.status.service.TriageStatusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/status")
@Tag(name = "Status")
public class TriageStatusApiController {

    private final TriageStatusService service;

    public TriageStatusApiController(TriageStatusService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "How the triage is configured")
    TriageStatusDto status() {
        return service.status();
    }
}
