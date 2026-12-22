package dev.casebase.knowledge;

import dev.casebase.commons.config.ConsumerConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Import;

@Import(ConsumerConfig.class)
@ConfigurationPropertiesScan
@SpringBootApplication
public class KnowledgeWorkerApplication {

    public static void main(String[] args) {
        SpringApplication.run(KnowledgeWorkerApplication.class, args);
    }
}
