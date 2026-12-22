package dev.casebase.triage;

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
@Import(TriageTestConfiguration.class)
@TestPropertySource(properties = {"spring.ai.model.chat=none", "casebase.security.api-key=test-key",
    "casebase.redaction.terms=Acme", "casebase.cache.enabled=false", "casebase.llm.model=fake",
    "casebase.llm.prices[0].model=fake", "casebase.llm.prices[0].input=1", "casebase.llm.prices[0].output=5",
    "casebase.github.webhook-secret=hook-secret", "casebase.github.token=t", "casebase.github.repos=acme/shop",
    "resilience4j.retry.instances.llm.wait-duration=10ms", "resilience4j.retry.instances.knowledge.wait-duration=10ms",
    "casebase.consumer.retry.initial-interval=50ms", "casebase.consumer.retry.attempts=1"})
public @interface IntegrationTest {
}
