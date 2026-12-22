package dev.casebase.knowledge.domain.supportcase.dtos;

import java.time.LocalDate;
import java.util.List;

import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CaseRequestDto(
        @Size(max = 200) @Pattern(regexp = "[\\w./#-]+", message = "only letters, digits and . / # - _") String externalRef,
        @Size(max = 120) String system, @Size(max = 120) String module, List<Stack> stack, List<@NotBlank String> tags,
        LocalDate resolvedAt, @NotBlank @Size(max = 500) String title, @NotBlank String symptom, String rootCause,
        @NotBlank String solution, List<@NotBlank String> filesChanged, List<@Valid CaseQueryDto> queries,
        String lessons) {

    public CaseRequestDto withReference(String reference) {
        return new CaseRequestDto(reference, system, module, stack, tags, resolvedAt, title, symptom, rootCause, solution,
            filesChanged, queries, lessons);
    }
}
