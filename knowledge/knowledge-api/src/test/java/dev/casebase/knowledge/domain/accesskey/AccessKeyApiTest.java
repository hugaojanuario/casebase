package dev.casebase.knowledge.domain.accesskey;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.casebase.commons.security.ApiKeyFilter;
import dev.casebase.knowledge.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@IntegrationTest
class AccessKeyApiTest {

    @Autowired
    WebApplicationContext context;
    @Autowired
    ApiKeyFilter filter;

    /** Without the default header, so each request says which key it uses. */
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filter).build();
    }

    static MockHttpServletRequestBuilder with(String key, MockHttpServletRequestBuilder request) {
        return request.header(ApiKeyFilter.HEADER, key).contentType(MediaType.APPLICATION_JSON);
    }

    String create(String name) throws Exception {
        return mvc.perform(with("test-key", post("/access-keys")).content("{\"name\":\"" + name + "\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void aPersonalKeyWorksUntilItIsRevoked() throws Exception {
        String created = create("Ana");
        String key = JsonPath.read(created, "$.key");
        mvc.perform(with(key, get("/access-keys/me"))).andExpect(jsonPath("$.name").value("Ana"))
            .andExpect(jsonPath("$.admin").value(false));
        mvc.perform(with("test-key", post("/access-keys")).content("{\"name\":\"ana\"}")).andExpect(status().isConflict());
        mvc.perform(with("test-key", get("/access-keys"))).andExpect(jsonPath("$.content[0].lastUsedAt").isNotEmpty())
            .andExpect(jsonPath("$.content[0].key").doesNotExist());

        mvc.perform(with(key, post("/cases")).content("{\"title\":\"t\",\"symptom\":\"s\",\"solution\":\"x\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.registeredBy").value("Ana"));

        mvc.perform(with("test-key", delete("/access-keys/" + JsonPath.read(created, "$.id"))))
            .andExpect(status().isNoContent());
        mvc.perform(with(key, get("/cases"))).andExpect(status().isUnauthorized());
        create("Ana");
    }

    @Test
    void aPersonalKeyCannotManageTheInstallation() throws Exception {
        String key = JsonPath.read(create("Bia"), "$.key");
        mvc.perform(with(key, get("/access-keys"))).andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("forbidden"));
        mvc.perform(with(key, post("/access-keys")).content("{\"name\":\"x\"}")).andExpect(status().isForbidden());
        mvc.perform(with(key, post("/admin/reindex"))).andExpect(status().isForbidden());
        mvc.perform(with(key, delete("/code-files").param("repo", "a/b"))).andExpect(status().isForbidden());
        mvc.perform(with(key, put("/code-files")).content("{\"repo\":\"a/b\",\"files\":[{\"path\":\"a\",\"language\":\"x\"}]}"))
            .andExpect(status().isForbidden());
    }
}
