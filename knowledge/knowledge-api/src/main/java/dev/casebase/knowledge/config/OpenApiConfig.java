package dev.casebase.knowledge.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI knowledgeOpenApi() {
        return new OpenAPI().info(new Info()
            .title("casebase knowledge API")
            .description("Systems, modules, resolved cases, table schemas and saved queries.")
            .version("v1"));
    }
}
