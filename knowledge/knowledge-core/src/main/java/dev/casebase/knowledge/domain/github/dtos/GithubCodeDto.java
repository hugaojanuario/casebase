package dev.casebase.knowledge.domain.github.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GithubCodeDto(@NotBlank @Size(max = 200) @Pattern(regexp = "[A-Za-z0-9_-]+") String code) {
}
