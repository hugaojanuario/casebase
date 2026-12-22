package dev.casebase.knowledge.domain.codefile.dtos;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record CodeFileBatchDto(@NotBlank @Size(max = 200) String repo,
        @NotEmpty @Size(max = 500) List<@Valid CodeFileDto> files) {

    public record CodeFileDto(@NotBlank @Size(max = 1000) String path, @NotBlank @Size(max = 30) String language,
            List<String> symbols, String summary, String content) {
    }
}
