package dev.casebase.knowledge.domain.codefile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.casebase.knowledge.IntegrationTest;
import dev.casebase.knowledge.domain.chunk.service.IndexingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class CodeFileApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    IndexingService indexing;

    @Test
    void findsFilesByTheWordsInsideIdentifiers() throws Exception {
        String batch = """
            {"repo":"acme/shop","files":[
              {"path":"src/InvoiceExporter.java","language":"java","symbols":["InvoiceExporter","exportAll"]},
              {"path":"src/LoginFilter.java","language":"java","symbols":["LoginFilter"],"summary":"Checks the session"}]}
            """;
        for (int i = 0; i < 2; i++) {
            mvc.perform(put("/code-files").contentType(MediaType.APPLICATION_JSON).content(batch))
                .andExpect(status().isNoContent());
        }
        assertThat(indexing.indexRepo("acme/shop")).isEqualTo(2);
        assertThat(indexing.indexRepo("acme/shop")).isZero();
        for (String mode : new String[] {"FULL_TEXT", "VECTOR", "HYBRID"}) {
            mvc.perform(get("/code-files/search").param("q", "invoice exporter").param("repo", "acme/shop")
                    .param("mode", mode))
                .andExpect(jsonPath("$[0].path").value("src/InvoiceExporter.java"));
        }
        mvc.perform(delete("/code-files").param("repo", "acme/shop")).andExpect(status().isNoContent());
        mvc.perform(get("/code-files/search").param("q", "invoice exporter").param("repo", "acme/shop"))
            .andExpect(jsonPath("$.length()").value(0));
    }
}
