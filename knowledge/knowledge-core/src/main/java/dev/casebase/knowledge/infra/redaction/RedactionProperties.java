package dev.casebase.knowledge.infra.redaction;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("casebase.redaction")
public record RedactionProperties(@DefaultValue List<String> terms, @DefaultValue List<Rule> rules) {

    public record Rule(String pattern, String replacement) {
    }
}
