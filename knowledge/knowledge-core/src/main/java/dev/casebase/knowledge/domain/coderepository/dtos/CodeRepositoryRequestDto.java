package dev.casebase.knowledge.domain.coderepository.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CodeRepositoryRequestDto(@NotBlank @Size(max = 500) String url,
        @Size(max = 200) @Pattern(regexp = "|\\w[\\w./-]*", message = "is not a valid branch name") String branch) {
}
