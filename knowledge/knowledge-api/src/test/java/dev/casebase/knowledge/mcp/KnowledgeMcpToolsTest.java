package dev.casebase.knowledge.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.http.HttpRequest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.casebase.knowledge.IntegrationTest;
import dev.casebase.commons.security.ApiKeyFilter;
import dev.casebase.knowledge.domain.accesskey.service.AccessKeyService;
import dev.casebase.knowledge.domain.chunk.service.IndexingService;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto;
import dev.casebase.knowledge.domain.codefile.dtos.CodeFileBatchDto.CodeFileDto;
import dev.casebase.knowledge.domain.codefile.service.CodeFileService;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.GetPromptRequest;
import io.modelcontextprotocol.spec.McpSchema.GetPromptResult;
import io.modelcontextprotocol.spec.McpSchema.ReadResourceRequest;
import io.modelcontextprotocol.spec.McpSchema.ReadResourceResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

@IntegrationTest
class KnowledgeMcpToolsTest {

    static final String CASE = """
        ---
        id: MCP-1
        system: portal
        module: login
        stack: [angular]
        ---
        # Zebra token expires too early
        ## Symptom
        Users are logged out after one minute.
        ## Solution
        Read the expiry in seconds.
        ## Queries
        ```oracle
        SELECT * FROM sessions
        ```
        """;

    @LocalServerPort
    int port;
    @Autowired
    CodeFileService files;
    @Autowired
    IndexingService indexing;
    @Autowired
    AccessKeyService keys;

    McpSyncClient client;

    McpSyncClient client(String key) {
        return McpClient.sync(HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
            .requestBuilder(HttpRequest.newBuilder().header(ApiKeyFilter.HEADER, key)).build()).build();
    }

    @BeforeEach
    void connect() {
        client = client("test-key");
        client.initialize();
    }

    @AfterEach
    void disconnect() {
        client.close();
    }

    CallToolResult call(String tool, Map<String, Object> arguments) {
        return client.callTool(CallToolRequest.builder(tool).arguments(arguments).build());
    }

    static String text(CallToolResult result) {
        return ((TextContent) result.content().getFirst()).text();
    }

    @Test
    void listsEveryToolWithADescription() {
        assertThat(client.listTools().tools()).extracting(Tool::name).containsExactlyInAnyOrder("search_similar_cases",
            "get_case", "search_code", "read_code_file", "search_documents",
            "get_document", "register_document", "get_module_context", "get_table_schema", "search_saved_queries", "register_case");
        assertThat(client.listTools().tools()).allSatisfy(t -> assertThat(t.description()).hasSizeGreaterThan(60));
    }

    @Test
    void registersThenFindsACase() {
        assertThat(text(call("register_case", Map.of("markdown", CASE)))).contains("MCP-1", "REGISTERED");
        assertThat(text(call("search_similar_cases", Map.of("query", "zebra token", "stack", "angular"))))
            .contains("MCP-1");
        assertThat(text(call("get_module_context", Map.of("system", "Portal", "module", "login"))))
            .contains("Zebra token", "SELECT * FROM sessions");
    }

    @Test
    void recordsWhoRegisteredTheCase() {
        try (McpSyncClient ana = client(keys.create("Ana by MCP").key())) {
            ana.initialize();
            Matcher id = Pattern.compile("\"id\":\"([^\"]+)\"").matcher(text(ana.callTool(CallToolRequest
                .builder("register_case").arguments(Map.of("markdown", CASE.replace("MCP-1", "MCP-2"))).build())));
            assertThat(id.find()).isTrue();
            assertThat(text(call("get_case", Map.of("id", id.group(1))))).contains("\"registeredBy\":\"Ana by MCP\"");
        }
    }

    @Test
    void registersThenFindsADocument() {
        String saved = text(call("register_document", Map.of("path", "zoo/penguins.md", "markdown",
            "# Penguin feeding\n\nThe penguin batch runs at 5 am.")));
        Matcher id = Pattern.compile("\"id\":\"([^\"]+)\"").matcher(saved);
        assertThat(id.find()).isTrue();
        indexing.indexDocument(UUID.fromString(id.group(1)));
        assertThat(text(call("search_documents", Map.of("query", "when does the penguin batch run"))))
            .contains("zoo/penguins.md", "5 am");
        assertThat(text(call("get_document", Map.of("id", id.group(1))))).contains("# Penguin feeding");
    }

    @Test
    void findsCode() {
        files.save(new CodeFileBatchDto("acme/zoo", List.of(
            new CodeFileDto("src/GiraffeFeeder.java", "java", List.of("GiraffeFeeder", "feedAll"), null,
                "class GiraffeFeeder {\n  String password = \"abc\";\n}"))));
        indexing.indexRepo("acme/zoo");
        assertThat(text(call("search_code", Map.of("query", "giraffe feeder")))).contains("acme/zoo", "GiraffeFeeder.java");
        assertThat(text(call("search_code", Map.of("query", "giraffe feeder", "repo", "acme/other"))))
            .doesNotContain("GiraffeFeeder.java");
        assertThat(text(call("read_code_file", Map.of("repo", "acme/zoo", "path", "src/GiraffeFeeder.java", "firstLine", 2))))
            .contains("[SECRET]", "\"firstLine\":2", "\"totalLines\":3").doesNotContain("abc", "class GiraffeFeeder");
    }

    @Test
    void explainsWhatWentWrong() {
        CallToolResult result = call("get_case", Map.of("id", "42"));
        assertThat(result.isError()).isTrue();
        assertThat(text(result)).contains("not found");
        assertThat(text(call("get_table_schema", Map.of("database", "HR", "table", "NOPE")))).contains("not found");
    }

    @Test
    void savesAFullTicketReportAndFindsItByItsNumber() {
        String report = """
            # Chamado 90210 — Quokka import stops

            | Campo | Valor |
            |---|---|
            | Status final | %s |

            ## 2. Problema relatado
            The quokka import stops halfway.

            ## 5. Causa raiz
            Unconfirmed: lock on the table.
            """;
        assertThat(call("register_case", Map.of("markdown", report.formatted("Pendente"))).isError()).isNotEqualTo(true);
        assertThat(text(call("get_case", Map.of("id", "90210")))).contains("Quokka import stops", "Status: Pendente");

        call("register_case", Map.of("markdown", report.formatted("Resolvido")));
        assertThat(text(call("get_case", Map.of("id", "#90210")))).doesNotContain("Pendente");
    }

    @Test
    void offersAPromptAndCasesAsResources() {
        GetPromptResult prompt = client.getPrompt(GetPromptRequest.builder("solve_ticket")
            .arguments(Map.of("ticket", "Zebra token expired")).build());
        assertThat(((TextContent) prompt.messages().getFirst().content()).text())
            .contains("search_similar_cases", "~/.config/casebase/repos.tsv", "Zebra token expired");

        Matcher id = Pattern.compile("\"id\":\"([^\"]+)\"").matcher(text(call("register_case", Map.of("markdown", CASE))));
        assertThat(id.find()).isTrue();
        ReadResourceResult resource = client.readResource(ReadResourceRequest.builder("case://" + id.group(1)).build());
        assertThat(((TextResourceContents) resource.contents().getFirst()).text())
            .contains("# Zebra token expires too early", "## Solution", "Read the expiry in seconds.");
    }

    @Test
    void rejectsAWrongKey() {
        try (McpSyncClient intruder = client("wrong")) {
            assertThatThrownBy(intruder::initialize).isInstanceOf(Exception.class);
        }
    }
}
