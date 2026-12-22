package dev.casebase.importer;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("importer")
public record ImporterProperties(String githubUrl, String githubToken, String knowledgeUrl, String triageUrl,
        String apiKey) {
}
