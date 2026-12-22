package dev.casebase.knowledge.config;

import java.time.Duration;

import dev.casebase.events.EventType;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@Configuration
public class KafkaErrorConfig {

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<String, String> kafka,
            @Value("${casebase.worker.retry.attempts}") int attempts,
            @Value("${casebase.worker.retry.initial-interval}") Duration initialInterval,
            @Value("${casebase.worker.retry.max-interval}") Duration maxInterval) {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(attempts);
        backOff.setInitialInterval(initialInterval.toMillis());
        backOff.setMultiplier(3);
        backOff.setMaxInterval(maxInterval.toMillis());
        DefaultErrorHandler handler = new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafka,
            (message, error) -> new TopicPartition(message.topic() + EventType.DLQ_SUFFIX, 0)), backOff);
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }
}
