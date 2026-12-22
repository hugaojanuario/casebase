package dev.casebase.knowledge.config;

import dev.casebase.commons.config.MessagingConfig;
import dev.casebase.commons.config.ServiceConfig;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({ServiceConfig.class, MessagingConfig.class})
public class CoreConfig {
}
