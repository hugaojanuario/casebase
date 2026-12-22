package dev.casebase.triage.infra.knowledge;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("casebase.knowledge")
public record KnowledgeProperties(String url, String apiKey, Duration timeout) {
}
