package dev.casebase.knowledge.domain.accesskey.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccessKeyRequestDto(@NotBlank @Size(max = 120) String name) {
}
