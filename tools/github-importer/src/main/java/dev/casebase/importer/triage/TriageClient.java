package dev.casebase.importer.triage;

import java.util.Map;
import java.util.UUID;

import dev.casebase.importer.ImporterProperties;
import dev.casebase.importer.github.ImportedCase;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TriageClient {

    private final RestClient http;

    public TriageClient(RestClient.Builder builder, ImporterProperties properties) {
        this.http = builder.baseUrl(properties.triageUrl()).defaultHeader("X-API-Key", properties.apiKey()).build();
    }

    /** Only what the reporter wrote: the solution stays out. */
    public UUID openTicket(ImportedCase c) {
        return http.post().uri("/tickets?source=GITHUB").contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("externalRef", c.externalRef(), "description", c.title() + "\n\n" + c.symptom())).retrieve()
            .body(SavedTicket.class).id();
    }

    record SavedTicket(UUID id) {
    }
}
