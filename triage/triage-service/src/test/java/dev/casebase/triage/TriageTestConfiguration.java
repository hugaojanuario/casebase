package dev.casebase.triage;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import dev.casebase.commons.security.ApiKeyFilter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
class TriageTestConfiguration {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka-native:4.2.0")
            .withStartupAttempts(3);

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return POSTGRES;
    }

    @Bean
    @ServiceConnection
    KafkaContainer kafkaContainer() {
        return KAFKA;
    }

    @Bean
    FakeChatModel fakeChatModel() {
        return new FakeChatModel();
    }

    @Bean
    FakeKnowledgeApi fakeKnowledgeApi() {
        return new FakeKnowledgeApi();
    }

    @Bean
    FakeGithub fakeGithub() {
        return new FakeGithub();
    }

    @Bean
    DynamicPropertyRegistrar fakeUrls(FakeKnowledgeApi knowledge, FakeGithub github) {
        return registry -> {
            registry.add("casebase.knowledge.url", knowledge::url);
            registry.add("casebase.github.url", github::url);
        };
    }

    @Bean
    MockMvcBuilderCustomizer authenticatedMockMvc() {
        return builder -> builder.defaultRequest(get("/").header(ApiKeyFilter.HEADER, "test-key"));
    }
}
