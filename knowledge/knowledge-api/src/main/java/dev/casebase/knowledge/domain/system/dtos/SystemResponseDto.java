package dev.casebase.knowledge.domain.system.dtos;

import java.util.UUID;

import dev.casebase.knowledge.domain.system.SupportSystem;

public record SystemResponseDto(UUID id, String name, String description) {

    public SystemResponseDto(SupportSystem s) {
        this(s.getId(), s.getName(), s.getDescription());
    }
}
