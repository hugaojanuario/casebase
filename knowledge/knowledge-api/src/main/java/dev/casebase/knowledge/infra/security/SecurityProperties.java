package dev.casebase.knowledge.infra.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("casebase.security")
public record SecurityProperties(@DefaultValue("true") boolean enabled, @DefaultValue("") String apiKey) {

    public SecurityProperties {
        if (enabled && apiKey.isBlank()) {
            throw new IllegalArgumentException(
                "Set CASEBASE_API_KEY, or casebase.security.enabled=false to run without authentication.");
        }
    }
}
