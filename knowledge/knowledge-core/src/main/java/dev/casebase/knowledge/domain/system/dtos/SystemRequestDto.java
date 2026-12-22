package dev.casebase.knowledge.domain.system.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SystemRequestDto(@NotBlank @Size(max = 120) String name, @Size(max = 10000) String description) {
}
