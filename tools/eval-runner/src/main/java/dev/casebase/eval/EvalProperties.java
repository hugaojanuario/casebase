package dev.casebase.eval;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("eval")
public record EvalProperties(String knowledgeUrl, String triageUrl, String apiKey) {
}
