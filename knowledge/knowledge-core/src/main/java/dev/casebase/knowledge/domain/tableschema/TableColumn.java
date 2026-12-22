package dev.casebase.knowledge.domain.tableschema;

import jakarta.validation.constraints.NotBlank;

public record TableColumn(@NotBlank String name, @NotBlank String type, boolean nullable, String description) {
}
