package dev.casebase.knowledge.domain.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import dev.casebase.knowledge.IntegrationTest;
import dev.casebase.knowledge.domain.chunk.service.IndexingService;
import dev.casebase.knowledge.domain.document.service.DocumentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class StatusApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    DocumentService documents;
    @Autowired
    IndexingService indexing;

    int waiting() throws Exception {
        return JsonPath.read(mvc.perform(get("/status")).andExpect(status().isOk())
            .andExpect(jsonPath("$.embeddingModel").value("fake")).andExpect(jsonPath("$.redactionTerms").value(1))
            .andReturn().getResponse().getContentAsString(), "$.content.documentsWaiting");
    }

    @Test
    void showsWhatStillWaitsForTheIndex() throws Exception {
        int before = waiting();
        UUID id = documents.register("status/" + UUID.randomUUID(), "text").getId();
        assertThat(waiting()).isEqualTo(before + 1);
        indexing.indexDocument(id);
        assertThat(waiting()).isEqualTo(before);
    }
}
