package dev.casebase.knowledge;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {"casebase.storage.path=target/test-storage", "casebase.redaction.terms=Acme",
    "casebase.outbox.enabled=false", "casebase.cache.enabled=false", "spring.kafka.admin.auto-create=false",
    "spring.ai.model.embedding=none", "casebase.security.api-key=" + TestcontainersConfiguration.API_KEY})
public @interface IntegrationTest {
}
