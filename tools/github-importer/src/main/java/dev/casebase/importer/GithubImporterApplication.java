package dev.casebase.importer;

import dev.casebase.codemap.SymbolExtractor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Import;

@ConfigurationPropertiesScan
@Import(SymbolExtractor.class)
@SpringBootApplication
public class GithubImporterApplication {

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(GithubImporterApplication.class, args)));
    }
}
