package dev.casebase.knowledge.domain.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;

import com.jayway.jsonpath.JsonPath;
import dev.casebase.commons.security.ApiKeyFilter;
import dev.casebase.knowledge.IntegrationTest;
import dev.casebase.knowledge.domain.github.service.GithubAppService;
import dev.casebase.knowledge.infra.crypto.SecretBox;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@IntegrationTest
class GithubAppApiTest {

    static final FakeGithubApp GITHUB = new FakeGithubApp();

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("casebase.github-app.api-url", GITHUB::url);
        registry.add("casebase.secret-key", () -> "a secret of the test");
    }

    @Autowired
    WebApplicationContext context;
    @Autowired
    ApiKeyFilter filter;
    @Autowired
    GithubAppService service;
    @Autowired
    JdbcClient jdbc;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filter).build();
        service.disconnect();
    }

    static MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
        return request.header(ApiKeyFilter.HEADER, "test-key").contentType(MediaType.APPLICATION_JSON);
    }

    @Test
    void connectsAndReadsThePrivateRepositoriesOfAnOrganization() throws Exception {
        mvc.perform(admin(get("/github"))).andExpect(jsonPath("$.connected").value(false));
        mvc.perform(admin(post("/github")).content("{\"code\":\"good\"}")).andExpect(status().isOk())
            .andExpect(jsonPath("$.installUrl").value("https://github.com/apps/casebase-x/installations/new"));

        mvc.perform(admin(get("/github/repositories"))).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[1].name").value("acme/secret")).andExpect(jsonPath("$[1].hidden").value(true))
            .andExpect(jsonPath("$[1].registered").value(false));

        GITHUB.tokenRequests.clear();
        assertThat(service.tokenFor(URI.create("https://github.com/acme/secret.git"))).contains("installation-7");
        assertThat(GITHUB.tokenRequests).singleElement().asString().contains("\"secret\"").contains("\"contents\":\"read\"");
        assertThat(service.tokenFor(URI.create("https://github.com/other/repo.git"))).isEmpty();
        assertThat(service.tokenFor(URI.create("https://gitlab.com/acme/secret.git"))).isEmpty();

        assertThat(jdbc.sql("select private_key from github_app").query(String.class).single()).doesNotContain("PRIVATE KEY");
        mvc.perform(admin(delete("/github"))).andExpect(status().isNoContent());
        assertThat(service.tokenFor(URI.create("https://github.com/acme/secret.git"))).isEmpty();
    }

    @Test
    void refusesABadCodeAndPersonalKeys() throws Exception {
        mvc.perform(admin(post("/github")).content("{\"code\":\"old\"}")).andExpect(status().isUnprocessableContent());
        mvc.perform(admin(post("/github")).content("{\"code\":\"../x\"}")).andExpect(status().isBadRequest());
        mvc.perform(admin(get("/github/repositories"))).andExpect(status().isUnprocessableContent());

        String key = JsonPath.read(mvc.perform(admin(post("/access-keys")).content("{\"name\":\"Caio\"}"))
            .andReturn().getResponse().getContentAsString(), "$.key");
        mvc.perform(get("/github").header(ApiKeyFilter.HEADER, key)).andExpect(status().isForbidden());
    }

    @Test
    void aSecretOnlyOpensWithTheKeyThatClosedIt() {
        String closed = new SecretBox("one").close("text");
        assertThat(new SecretBox("one").open(closed)).isEqualTo("text");
        assertThatThrownBy(() -> new SecretBox("two").open(closed)).isInstanceOf(IllegalStateException.class);
    }
}
