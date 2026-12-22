package dev.casebase.commons.config;

import java.util.stream.Stream;

import dev.casebase.events.EventCodec;
import dev.casebase.events.EventType;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class MessagingConfig {

    @Bean
    EventCodec eventCodec(JsonMapper json) {
        return new EventCodec(json);
    }

    @Bean
    NewTopics casebaseTopics(@Value("${casebase.kafka.partitions}") int partitions) {
        return new NewTopics(EventType.topics().stream()
            .flatMap(t -> Stream.of(TopicBuilder.name(t).partitions(partitions).build(),
                TopicBuilder.name(t + EventType.DLQ_SUFFIX).partitions(1).build()))
            .toArray(NewTopic[]::new));
    }
}
