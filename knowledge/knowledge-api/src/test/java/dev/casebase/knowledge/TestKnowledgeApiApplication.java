package dev.casebase.knowledge;

import org.springframework.boot.SpringApplication;

public class TestKnowledgeApiApplication {

    public static void main(String[] args) {
        SpringApplication.from(KnowledgeApiApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
