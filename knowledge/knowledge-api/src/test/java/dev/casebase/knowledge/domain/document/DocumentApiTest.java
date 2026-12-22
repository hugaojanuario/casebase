package dev.casebase.knowledge.domain.document;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.Charset;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import dev.casebase.knowledge.IntegrationTest;
import dev.casebase.knowledge.domain.chunk.service.IndexingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class DocumentApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    IndexingService indexing;

    String save(String path, String markdown, Charset charset) throws Exception {
        return JsonPath.read(mvc.perform(multipart("/documents/import")
                .file(new MockMultipartFile("file", "x.md", "text/markdown", markdown.getBytes(charset))).param("path", path))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    @Test
    void savesRedactsFindsAndDeletes() throws Exception {
        String id = save("rules/shipping.md", "# Regras de expedição\n\nHipopótamos só viajam às terças, diz x@example.com.",
            Charset.forName("windows-1252"));
        indexing.indexDocument(UUID.fromString(id));
        for (String mode : new String[] {"FULL_TEXT", "VECTOR", "HYBRID"}) {
            mvc.perform(get("/documents/search").param("q", "hipopótamos viajam").param("mode", mode))
                .andExpect(jsonPath("$[0].path").value("rules/shipping.md"))
                .andExpect(jsonPath("$[0].title").value("Regras de expedição"));
        }
        mvc.perform(get("/documents/" + id)).andExpect(jsonPath("$.content")
            .value("# Regras de expedição\n\nHipopótamos só viajam às terças, diz [EMAIL]."));

        mvc.perform(delete("/documents/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/documents/search").param("q", "hipopótamos viajam").param("mode", "FULL_TEXT"))
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void theSamePathReplacesTheDocument() throws Exception {
        Charset utf8 = Charset.forName("UTF-8");
        String id = save("rules/a.md", "# One", utf8);
        org.assertj.core.api.Assertions.assertThat(save("rules/a.md", "# Two", utf8)).isEqualTo(id);
        mvc.perform(get("/documents/" + id)).andExpect(jsonPath("$.title").value("Two"));
    }
}
