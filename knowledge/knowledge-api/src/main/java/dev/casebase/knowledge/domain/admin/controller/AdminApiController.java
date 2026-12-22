package dev.casebase.knowledge.domain.admin.controller;

import dev.casebase.commons.security.AdminOnly;
import dev.casebase.knowledge.domain.admin.dtos.AdminResultDto;
import dev.casebase.knowledge.domain.admin.service.DlqService;
import dev.casebase.knowledge.domain.admin.service.ReindexService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@AdminOnly
@RestController
@RequestMapping("/admin")
@Tag(name = "Admin")
public class AdminApiController {

    private final ReindexService reindex;
    private final DlqService dlq;

    public AdminApiController(ReindexService reindex, DlqService dlq) {
        this.reindex = reindex;
        this.dlq = dlq;
    }

    @PostMapping("/reindex")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Index everything again, for example after changing the embedding model")
    AdminResultDto reindex() {
        return new AdminResultDto(reindex.reindexAll());
    }

    @PostMapping("/dlq/{eventType}/reprocess")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Send the dead letters of an event type (case.registered) back to its topic")
    AdminResultDto reprocess(@PathVariable String eventType) {
        return new AdminResultDto(dlq.reprocess(eventType));
    }
}
