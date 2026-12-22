package dev.casebase.knowledge.domain.profile;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;

import com.jayway.jsonpath.JsonPath;
import dev.casebase.commons.security.ApiKeyFilter;
import dev.casebase.knowledge.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@IntegrationTest
class ProfileApiTest {

    private static final String ADMIN = "test-key";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n', 0, 0, 0, 1};

    @Autowired
    WebApplicationContext context;
    @Autowired
    ApiKeyFilter filter;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filter).build();
    }

    @Test
    void eachPersonHasTheirOwnPhoto() throws Exception {
        String key = JsonPath.read(mvc.perform(post("/access-keys").header(ApiKeyFilter.HEADER, ADMIN)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Admin\"}"))
            .andReturn().getResponse().getContentAsString(), "$.key");
        send(key, PNG, 204);

        mvc.perform(get("/profile/photo").header(ApiKeyFilter.HEADER, key)).andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.IMAGE_PNG)).andExpect(content().bytes(PNG));
        mvc.perform(get("/profile/photo").header(ApiKeyFilter.HEADER, ADMIN)).andExpect(status().isNoContent());

        mvc.perform(delete("/profile/photo").header(ApiKeyFilter.HEADER, key)).andExpect(status().isNoContent());
        mvc.perform(get("/profile/photo").header(ApiKeyFilter.HEADER, key)).andExpect(status().isNoContent());
    }

    @Test
    void acceptsOnlySmallImages() throws Exception {
        send(ADMIN, "<svg onload=alert(1)>".getBytes(), 422);
        send(ADMIN, Arrays.copyOf(PNG, 512 * 1024 + 1), 422);
    }

    private void send(String key, byte[] body, int expected) throws Exception {
        mvc.perform(put("/profile/photo").header(ApiKeyFilter.HEADER, key).contentType(MediaType.IMAGE_PNG).content(body))
            .andExpect(status().is(expected));
    }
}
