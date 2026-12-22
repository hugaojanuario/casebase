package dev.casebase.knowledge.domain.tableschema;

import static org.hamcrest.Matchers.hasItem;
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
class DatabaseKnowledgeApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void findsATableByKindOrOwner() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(put("/table-schemas").contentType(MediaType.APPLICATION_JSON).content("""
                    {"databaseKind":"ORACLE","owner":"HR","tableName":"EMPLOYEES","description":"Employees",
                     "columns":[{"name":"EMPLOYEE_ID","type":"NUMBER(6)","nullable":false,"description":"Primary key"}]}
                    """))
                .andExpect(status().isOk());
        }
        for (String database : new String[] {"oracle", "hr"}) {
            mvc.perform(get("/table-schemas/" + database + "/employees"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].columns[0].name").value("EMPLOYEE_ID"));
        }
        mvc.perform(get("/table-schemas/oracle/missing")).andExpect(status().isNotFound());
    }

    @Test
    void searchesSavedQueriesByDialect() throws Exception {
        mvc.perform(post("/saved-queries").contentType(MediaType.APPLICATION_JSON).content("""
                {"title":"Locked sessions","dialect":"ORACLE","sql":"SELECT * FROM v$session","tags":["lock"]}
                """))
            .andExpect(status().isCreated());
        mvc.perform(get("/saved-queries/search").param("q", "which session is locked"))
            .andExpect(jsonPath("$[*].title").value(hasItem("Locked sessions")));
        mvc.perform(get("/saved-queries/search").param("q", "locked").param("dialect", "SQLSERVER"))
            .andExpect(jsonPath("$.length()").value(0));
    }
}
