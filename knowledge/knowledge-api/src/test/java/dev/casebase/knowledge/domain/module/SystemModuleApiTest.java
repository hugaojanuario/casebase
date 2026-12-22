package dev.casebase.knowledge.domain.module;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.casebase.knowledge.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class SystemModuleApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void createsASystemOnce() throws Exception {
        String body = "{\"name\":\"payroll\",\"description\":\"Owner: bob@example.com\"}";
        mvc.perform(post("/systems").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.description").value("Owner: [EMAIL]"));
        mvc.perform(post("/systems").contentType(MediaType.APPLICATION_JSON).content(body.replace("payroll", "PAYROLL")))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("conflict"));
    }

    @Test
    void registeringAModuleAgainReplacesItsDescription() throws Exception {
        for (String description : new String[] {"old", "new"}) {
            mvc.perform(put("/modules").contentType(MediaType.APPLICATION_JSON).content("""
                    {"system":"crm","name":"contacts","description":"%s","stack":["java","sql server"],"paths":["src/crm"]}
                    """.formatted(description)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.description").value(description))
                .andExpect(jsonPath("$.stack[1]").value("SQLSERVER"));
        }
        mvc.perform(get("/modules").param("size", "100"))
            .andExpect(jsonPath("$.content[?(@.system=='crm')].description").value("new"));
    }
}
