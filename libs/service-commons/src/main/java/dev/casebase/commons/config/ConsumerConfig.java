package dev.casebase.commons.config;

import java.time.Duration;

import dev.casebase.events.EventType;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

/** Retry with growing waits, then the dead letter topic. A message that cannot be read goes there at once. */
@Configuration
public class ConsumerConfig {

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<String, String> kafka, MeterRegistry meters,
            @Value("${casebase.consumer.retry.attempts:4}") int attempts,
            @Value("${casebase.consumer.retry.initial-interval:1s}") Duration initialInterval,
            @Value("${casebase.consumer.retry.max-interval:30s}") Duration maxInterval) {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(attempts);
        backOff.setInitialInterval(initialInterval.toMillis());
        backOff.setMultiplier(3);
        backOff.setMaxInterval(maxInterval.toMillis());
        DefaultErrorHandler handler = new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafka,
            (message, error) -> {
                meters.counter("casebase.dlq", "topic", message.topic()).increment();
                return new TopicPartition(message.topic() + EventType.DLQ_SUFFIX, 0);
            }), backOff);
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }
}
