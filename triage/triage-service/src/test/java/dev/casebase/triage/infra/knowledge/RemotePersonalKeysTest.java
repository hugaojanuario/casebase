package dev.casebase.triage.infra.knowledge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.casebase.commons.security.ApiKeyFilter;
import dev.casebase.triage.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@IntegrationTest
class RemotePersonalKeysTest {

    @Autowired
    WebApplicationContext context;
    @Autowired
    ApiKeyFilter filter;

    @Test
    void acceptsTheKeysOfTheKnowledgeApi() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filter).build();
        mvc.perform(get("/triages").header(ApiKeyFilter.HEADER, "cb_ana")).andExpect(status().isOk());
        mvc.perform(get("/triages").header(ApiKeyFilter.HEADER, "cb_unknown")).andExpect(status().isUnauthorized());
    }
}
