package dev.casebase.knowledge.domain.coderepository;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.casebase.knowledge.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class CodeRepositoryApiTest {

    @Autowired
    MockMvc mvc;

    ResultActions add(String url) throws Exception {
        return mvc.perform(post("/repositories").contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"" + url + "\"}"));
    }

    @Test
    void registersUpdatesAndRemoves() throws Exception {
        String id = JsonPath.read(add("https://GitHub.com/acme-org/shop/").andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("acme-org/shop")).andExpect(jsonPath("$.status").value("QUEUED"))
            .andExpect(jsonPath("$.url").value("https://github.com/acme-org/shop.git"))
            .andReturn().getResponse().getContentAsString(), "$.id");
        add("https://github.com/acme-org/shop.git").andExpect(status().isConflict());
        mvc.perform(post("/repositories/" + id + "/sync")).andExpect(status().isAccepted());
        mvc.perform(get("/repositories")).andExpect(jsonPath("$.content[0].name").value("acme-org/shop"));
        mvc.perform(delete("/repositories/" + id)).andExpect(status().isNoContent());
        mvc.perform(delete("/repositories/" + id)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://github.com/a/b", "file:///etc/passwd", "https://user:pw@github.com/a/b", "git@github.com:a/b",
        "https://github.com:8443/a/b", "https://github.com/a", "https://github.com/a/../b", "https://github.com/a/b?x=1"})
    void refusesOtherAddresses(String url) throws Exception {
        add(url).andExpect(status().isUnprocessableContent());
    }

    @Test
    void refusesUnknownHosts() throws Exception {
        add("https://169.254.169.254/a/b").andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value(containsString("GIT_ALLOWED_HOSTS")));
    }
}
