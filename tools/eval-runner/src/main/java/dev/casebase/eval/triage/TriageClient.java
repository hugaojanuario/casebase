package dev.casebase.eval.triage;

import java.util.Map;

import dev.casebase.eval.EvalProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TriageClient {

    private final RestClient http;

    public TriageClient(RestClient.Builder builder, EvalProperties properties) {
        this.http = builder.baseUrl(properties.triageUrl()).defaultHeader("X-API-Key", properties.apiKey()).build();
    }

    public TriageAnswer triage(SourceCase c) {
        return http.post().uri("/triages").contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("description", c.title() + "\n\n" + c.symptom())).retrieve().body(TriageAnswer.class)
            .of(c.externalRef());
    }

    public void saveRun(String dataset, Map<String, String> config, Map<String, Double> metrics) {
        http.post().uri("/eval-runs").contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("datasetVersion", dataset, "config", config, "metrics", metrics)).retrieve().toBodilessEntity();
    }
}
