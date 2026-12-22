package dev.casebase.knowledge.config;

import java.nio.file.Path;

import dev.casebase.knowledge.infra.storage.LocalStorageService;
import dev.casebase.knowledge.infra.storage.S3StorageService;
import dev.casebase.knowledge.infra.storage.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.s3.S3Client;

@Configuration
public class StorageConfig {

    @Bean
    @ConditionalOnProperty(name = "casebase.storage.type", havingValue = "local", matchIfMissing = true)
    StorageService localStorageService(@Value("${casebase.storage.path}") Path path) {
        return new LocalStorageService(path);
    }

    @Bean
    @ConditionalOnProperty(name = "casebase.storage.type", havingValue = "s3")
    S3Client s3Client() {
        return S3Client.create();
    }

    @Bean
    @ConditionalOnProperty(name = "casebase.storage.type", havingValue = "s3")
    StorageService s3StorageService(S3Client s3, @Value("${casebase.storage.bucket}") String bucket) {
        return new S3StorageService(s3, bucket);
    }
}
