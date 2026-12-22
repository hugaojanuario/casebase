package dev.casebase.triage.infra.llm;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("casebase.llm")
public record LlmProperties(String model, @DefaultValue("24h") Duration cacheTtl, @DefaultValue List<Price> prices) {

    /** In US dollars per million tokens. */
    public record Price(String model, BigDecimal input, BigDecimal output) {
    }

    public BigDecimal cost(String model, int inputTokens, int outputTokens) {
        return prices.stream().filter(p -> p.model().equals(model)).findFirst()
            .map(p -> p.input().multiply(BigDecimal.valueOf(inputTokens))
                .add(p.output().multiply(BigDecimal.valueOf(outputTokens)))
                .divide(BigDecimal.valueOf(1_000_000), 6, RoundingMode.HALF_UP))
            .orElse(BigDecimal.ZERO);
    }
}
