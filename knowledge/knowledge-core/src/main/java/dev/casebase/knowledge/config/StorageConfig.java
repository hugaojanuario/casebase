package dev.casebase.knowledge.config;

import java.nio.file.Path;

import dev.casebase.knowledge.infra.storage.LocalStorageService;
import dev.casebase.knowledge.infra.storage.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

    @Bean
    StorageService localStorageService(@Value("${casebase.storage.path}") Path path) {
        return new LocalStorageService(path);
    }
}
