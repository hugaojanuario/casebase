package dev.casebase.knowledge.domain.savedquery.dtos;

import java.util.List;

import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SavedQueryRequestDto(@NotBlank @Size(max = 300) String title, @NotNull DatabaseKind dialect,
        @NotBlank @Size(max = 50000) String sql, @Size(max = 10000) String description, List<@NotBlank String> tags) {
}
