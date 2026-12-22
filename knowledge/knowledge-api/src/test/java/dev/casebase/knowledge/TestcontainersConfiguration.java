package dev.casebase.knowledge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import dev.casebase.knowledge.infra.security.ApiKeyFilter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@TestConfiguration(proxyBeanMethods = false)
@Import(KnowledgeTestConfiguration.class)
class TestcontainersConfiguration {

    static final String API_KEY = "test-key";

    @Bean
    MockMvcBuilderCustomizer authenticatedMockMvc() {
        return builder -> builder.defaultRequest(get("/").header(ApiKeyFilter.HEADER, API_KEY));
    }
}
