package dev.casebase.importer.knowledge;

import java.util.List;
import java.util.Map;

import dev.casebase.importer.ImporterProperties;
import dev.casebase.importer.codemap.SourceFile;
import dev.casebase.importer.github.ImportedCase;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class KnowledgeClient {

    private final RestClient http;

    public KnowledgeClient(RestClient.Builder builder, ImporterProperties properties) {
        this.http = builder.baseUrl(properties.knowledgeUrl()).defaultHeader("X-API-Key", properties.apiKey()).build();
    }

    public void register(ImportedCase c) {
        http.post().uri("/cases?source=GITHUB").contentType(MediaType.APPLICATION_JSON).body(c).retrieve()
            .toBodilessEntity();
    }

    public void deleteCodeMap(String repo) {
        http.delete().uri("/code-files?repo={repo}", repo).retrieve().toBodilessEntity();
    }

    public void saveCodeFiles(String repo, List<SourceFile> files) {
        http.put().uri("/code-files").contentType(MediaType.APPLICATION_JSON).body(Map.of("repo", repo, "files", files))
            .retrieve().toBodilessEntity();
    }

    public void saveTableSchema(Map<?, ?> schema) {
        http.put().uri("/table-schemas").contentType(MediaType.APPLICATION_JSON).body(schema).retrieve()
            .toBodilessEntity();
    }
}
