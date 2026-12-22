package dev.casebase.knowledge.domain.module.dtos;

import java.util.List;

import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ModuleRequestDto(@NotBlank @Size(max = 120) String system, @NotBlank @Size(max = 120) String name,
        @Size(max = 20000) String description, List<Stack> stack, List<@NotBlank String> paths) {
}
