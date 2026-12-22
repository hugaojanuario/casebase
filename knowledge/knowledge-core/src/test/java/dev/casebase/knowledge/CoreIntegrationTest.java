package dev.casebase.knowledge;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {"spring.config.import=classpath:knowledge-core.yml", "spring.ai.model.embedding=none",
    "spring.kafka.admin.auto-create=false", "casebase.cache.enabled=false", "casebase.storage.path=target/test-storage"})
@Import(KnowledgeTestConfiguration.class)
public @interface CoreIntegrationTest {
}
