package dev.casebase.triage.domain.triage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.casebase.triage.FakeChatModel;
import dev.casebase.triage.FakeKnowledgeApi;
import dev.casebase.triage.IntegrationTest;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class TriageApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    FakeChatModel model;
    @Autowired
    FakeKnowledgeApi knowledge;
    @Autowired
    CircuitBreakerRegistry breakers;

    @BeforeEach
    void healthy() {
        model.answer("""
            {"probableCause":"The address is missing","suspectFiles":[3,99,1],"confidence":0.8}""");
        breakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    ResultActions triage(String description) throws Exception {
        return mvc.perform(post("/triages").contentType(MediaType.APPLICATION_JSON)
            .content("{\"description\":\"" + description + "\"}"));
    }

    @Test
    void suggestsStackFilesAndCause() throws Exception {
        triage("Export fails for Acme with NullPointerException {id}")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.stack").value("JAVA"))
            .andExpect(jsonPath("$.probableCause").value("The address is missing"))
            .andExpect(jsonPath("$.confidence").value(0.8))
            .andExpect(jsonPath("$.suspectFiles[*].path")
                .value(contains("src/Exporter.java", "src/Address.java", "src/ExportJob.java")))
            .andExpect(jsonPath("$.similarCases[*].externalRef").value(contains("acme/shop#1")))
            .andExpect(jsonPath("$.degraded").value(false))
            .andExpect(jsonPath("$.promptVersion").value("triage-v1"))
            .andExpect(jsonPath("$.costUsd").value(0.0015));
        assertThat(model.lastPrompt()).contains("{id}", "Error {500} in the export", "Check the address")
            .doesNotContain("Acme");
        mvc.perform(get("/triages")).andExpect(jsonPath("$.content[0].model").value("fake"));
    }

    @Test
    void answersWithoutTheModel() throws Exception {
        model.answer(null);
        triage("Export fails").andExpect(status().isCreated())
            .andExpect(jsonPath("$.degraded").value(true))
            .andExpect(jsonPath("$.probableCause").value(nullValue()))
            .andExpect(jsonPath("$.suspectFiles").value(hasSize(3)))
            .andExpect(jsonPath("$.similarCases").value(hasSize(1)));
        assertThat(model.calls()).as("one retry").isEqualTo(2);
    }

    @Test
    void stopsCallingAModelThatKeepsFailing() throws Exception {
        model.answer(null);
        for (int i = 0; i < 4; i++) {
            triage("Export fails").andExpect(status().isCreated());
        }
        assertThat(breakers.circuitBreaker("llm").getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(model.calls()).isEqualTo(4);
    }

    @Test
    void survivesAShortKnowledgeFailureAndReportsALongOne() throws Exception {
        knowledge.failNext(2);
        triage("Export fails").andExpect(status().isCreated());
        knowledge.failNext(3);
        triage("Export fails").andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.code").value("knowledge_unavailable"));
    }

    @Test
    void validatesTheTicketAndKeepsEvaluationRuns() throws Exception {
        triage(" ").andExpect(status().isBadRequest());
        mvc.perform(post("/eval-runs").contentType(MediaType.APPLICATION_JSON)
            .content("{\"datasetVersion\":\"v1\",\"config\":{\"model\":\"m\"},\"metrics\":{\"hit@5\":0.5}}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/eval-runs")).andExpect(jsonPath("$.content[0].metrics['hit@5']").value(0.5));
    }

    @Test
    void showsHowItIsConfigured() throws Exception {
        mvc.perform(get("/status")).andExpect(jsonPath("$.chatModel").value("fake"))
            .andExpect(jsonPath("$.webhookRepos[0]").value("acme/shop"));
    }
}
