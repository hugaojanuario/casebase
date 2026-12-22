package dev.casebase.knowledge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import dev.casebase.knowledge.infra.security.ApiKeyFilter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

    static final String API_KEY = "test-key";

    @Bean
    @Primary
    FakeEmbeddingClient fakeEmbeddingClient() {
        return new FakeEmbeddingClient();
    }

    @Bean
    MockMvcBuilderCustomizer authenticatedMockMvc() {
        return builder -> builder.defaultRequest(get("/").header(ApiKeyFilter.HEADER, API_KEY));
    }

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("pgvector/pgvector:pg17"));
    }

}
