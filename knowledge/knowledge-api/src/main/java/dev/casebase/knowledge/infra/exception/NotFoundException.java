package dev.casebase.knowledge.infra.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class NotFoundException extends DomainException {

    public NotFoundException(String entity, Object key) {
        super(entity + " not found: " + key);
    }

    @Override
    public String code() {
        return "not_found";
    }
}
