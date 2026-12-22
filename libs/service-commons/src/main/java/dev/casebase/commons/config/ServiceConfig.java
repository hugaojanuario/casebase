package dev.casebase.commons.config;

import dev.casebase.commons.cache.TextCache;
import dev.casebase.commons.redaction.RedactionProperties;
import dev.casebase.commons.redaction.Redactor;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
@Import(Redactor.class)
@EnableConfigurationProperties(RedactionProperties.class)
public class ServiceConfig {

    @Bean
    TextCache textCache(StringRedisTemplate redis, MeterRegistry meters,
            @Value("${casebase.cache.enabled:true}") boolean enabled) {
        return new TextCache(redis, meters, enabled);
    }
}
