package dev.casebase.knowledge.domain.supportcase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import dev.casebase.knowledge.IntegrationTest;
import dev.casebase.knowledge.domain.supportcase.repository.SupportCaseRepository;
import dev.casebase.knowledge.infra.storage.StorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class CaseApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    SupportCaseRepository cases;
    @Autowired
    StorageService storage;

    static String markdown(String ref, String title, String symptom) {
        return """
            ---
            id: %s
            system: billing
            module: invoice-export
            stack: [java, oracle]
            resolved_at: 2026-12-10
            ---
            # %s
            ## Sintoma
            %s
            ## Solução
            Correção aplicada para maria@example.com na Acme.
            ## Queries
            ```sql
            SELECT 1 FROM dual
            ```
            """.formatted(ref, title, symptom);
    }

    static String ref() {
        return "CASE-" + UUID.randomUUID();
    }

    @Test
    void importsRedactsAndFindsACase() throws Exception {
        String ref = ref();
        mvc.perform(post("/cases/import").contentType("text/markdown").content(markdown(ref,
                "Exportação de cartões trava", "Paralelepípedo não carrega").getBytes(StandardCharsets.UTF_8)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("REGISTERED"))
            .andExpect(jsonPath("$.solution").value("Correção aplicada para [EMAIL] na [REDACTED]."))
            .andExpect(jsonPath("$.queries[0].dialect").value("ORACLE"));

        mvc.perform(get("/cases/search").param("q", "paralelepipedos carregando").param("stack", "java"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].externalRef").value(hasItem(ref)));
        mvc.perform(get("/cases/search").param("q", "paralelepipedo").param("stack", "php"))
            .andExpect(jsonPath("$[*].externalRef").value(not(hasItem(ref))));

        SupportCase saved = cases.findByExternalRef(ref).orElseThrow();
        assertThat(new String(storage.read(saved.getStorageKey()), StandardCharsets.UTF_8))
            .contains("[EMAIL]").doesNotContain("maria@example.com", "Acme");
        mvc.perform(get("/cases/" + saved.getId())).andExpect(jsonPath("$.module").value("invoice-export"));
        mvc.perform(get("/cases").param("moduleId", saved.getModule().getId().toString()))
            .andExpect(jsonPath("$.content[*].externalRef").value(hasItem(ref)));
    }

    @Test
    void importingTheSameReferenceUpdatesTheCase() throws Exception {
        String ref = ref();
        for (String title : new String[] {"First title", "Second title"}) {
            mvc.perform(multipart("/cases/import").file(new MockMultipartFile("file", "case.md", "text/markdown",
                    markdown(ref, title, "Broken").getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isCreated());
        }
        SupportCase saved = cases.findByExternalRef(ref).orElseThrow();
        assertThat(saved.getTitle()).isEqualTo("Second title");
        assertThat(saved.getQueries()).hasSize(1);
    }

    @Test
    void importsNotesInAnyFormatAndDeletesThem() throws Exception {
        String path = "old/" + UUID.randomUUID() + ".md";
        for (String fix : new String[] {"Reiniciar", "Aumentar a memória"}) {
            mvc.perform(multipart("/cases/import-notes").file(new MockMultipartFile("file", "n.md", "text/markdown",
                    ("# Serviço caiu\n## Problema\nFora do ar\n## Correção\n" + fix).getBytes(StandardCharsets.UTF_8)))
                    .param("path", path))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.solution").value(fix));
        }
        SupportCase saved = cases.findByExternalRef(path.replace(".md", "")).orElseThrow();
        mvc.perform(delete("/cases/" + saved.getId())).andExpect(status().isNoContent());
        mvc.perform(get("/cases/" + saved.getId())).andExpect(status().isNotFound());
    }

    @Test
    void returnsProblemDetailsOnErrors() throws Exception {
        mvc.perform(post("/cases/import").contentType("text/markdown").content("no front matter"))
            .andExpect(status().isUnprocessableContent())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("business_rule"));
        mvc.perform(post("/cases").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[*].field").value(hasItem("symptom")));
        mvc.perform(post("/cases/import").contentType("text/markdown").content(markdown("a b", "t", "s")))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("validation"));
        mvc.perform(get("/cases/" + UUID.randomUUID()))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value(containsString("Case not found")));
        mvc.perform(get("/cases/search").param("q", " ")).andExpect(status().isBadRequest());
    }

    @Test
    void searchToleratesTsqueryOperators() throws Exception {
        mvc.perform(get("/cases/search").param("q", "a & b | !c :* <-> 'quoted'")).andExpect(status().isOk());
        mvc.perform(get("/cases/search").param("q", "the of").param("mode", "FULL_TEXT")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }
}
