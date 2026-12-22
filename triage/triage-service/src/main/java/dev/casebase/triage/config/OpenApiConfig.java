package dev.casebase.triage.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI triageOpenApi() {
        return new OpenAPI().info(new Info()
            .title("casebase triage API")
            .description("First analysis of new tickets and evaluation results.")
            .version("v1"));
    }
}
