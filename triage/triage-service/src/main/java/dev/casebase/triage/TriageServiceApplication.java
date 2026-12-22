package dev.casebase.triage;

import dev.casebase.commons.config.ApiConfig;
import dev.casebase.commons.config.ConsumerConfig;
import dev.casebase.commons.config.MessagingConfig;
import dev.casebase.commons.config.ServiceConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Import;

@Import({ServiceConfig.class, ApiConfig.class, MessagingConfig.class, ConsumerConfig.class})
@ConfigurationPropertiesScan
@SpringBootApplication
public class TriageServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TriageServiceApplication.class, args);
    }
}
