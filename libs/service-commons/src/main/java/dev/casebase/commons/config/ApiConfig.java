package dev.casebase.commons.config;

import dev.casebase.commons.exception.ApiExceptionHandler;
import dev.casebase.commons.security.AdminInterceptor;
import dev.casebase.commons.security.ApiKeyFilter;
import dev.casebase.commons.security.SecurityProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** For services with a public API, which must have a {@link dev.casebase.commons.security.PersonalKeys} bean. Workers only need {@link ServiceConfig}. */
@Configuration
@Import({ApiKeyFilter.class, AdminInterceptor.class, ApiExceptionHandler.class})
@EnableConfigurationProperties(SecurityProperties.class)
public class ApiConfig {
}
