package dev.casebase.knowledge.domain.tableschema.dtos;

import java.util.List;

import dev.casebase.knowledge.domain.tableschema.TableColumn;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TableSchemaRequestDto(@NotNull DatabaseKind databaseKind, @NotBlank @Size(max = 128) String owner,
        @NotBlank @Size(max = 128) String tableName, @Size(max = 10000) String description,
        @NotEmpty List<@Valid TableColumn> columns) {
}
