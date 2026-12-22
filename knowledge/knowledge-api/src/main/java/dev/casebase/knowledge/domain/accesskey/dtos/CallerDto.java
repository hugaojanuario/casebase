package dev.casebase.knowledge.domain.accesskey.dtos;

import dev.casebase.commons.security.Caller;

public record CallerDto(String name, boolean admin) {

    public CallerDto(Caller c) {
        this(c.name(), c.admin());
    }
}
