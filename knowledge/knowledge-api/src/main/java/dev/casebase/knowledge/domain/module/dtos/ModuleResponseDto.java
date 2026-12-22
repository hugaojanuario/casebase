package dev.casebase.knowledge.domain.module.dtos;

import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.module.SystemModule;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;

public record ModuleResponseDto(UUID id, String system, String name, String description, List<Stack> stack,
        List<String> paths) {

    public ModuleResponseDto(SystemModule m) {
        this(m.getId(), m.getSystem().getName(), m.getName(), m.getDescription(), m.getStack(), m.getPaths());
    }
}
