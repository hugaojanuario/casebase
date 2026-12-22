package dev.casebase.triage.infra.knowledge;

import dev.casebase.commons.exception.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class KnowledgeUnavailableException extends DomainException {

    public KnowledgeUnavailableException(Throwable cause) {
        super("The knowledge base is unavailable. Try again soon.", cause);
    }

    @Override
    public String code() {
        return "knowledge_unavailable";
    }
}
