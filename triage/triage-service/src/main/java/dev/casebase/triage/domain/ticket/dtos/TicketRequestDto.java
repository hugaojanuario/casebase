package dev.casebase.triage.domain.ticket.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TicketRequestDto(@NotBlank @Size(max = 20000) String description, @Size(max = 200) String repo,
        @Size(max = 200) String externalRef) {
}
