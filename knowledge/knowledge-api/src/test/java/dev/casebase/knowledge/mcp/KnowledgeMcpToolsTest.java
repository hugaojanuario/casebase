package dev.casebase.knowledge.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.http.HttpRequest;
import java.util.Map;

import dev.casebase.knowledge.IntegrationTest;
import dev.casebase.knowledge.infra.security.ApiKeyFilter;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
            "get_case", "get_module_context", "get_table_schema", "search_saved_queries", "register_case");
        assertThat(client.listTools().tools()).allSatisfy(t -> assertThat(t.description()).hasSizeGreaterThan(80));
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
    void explainsWhatWentWrong() {
        CallToolResult result = call("get_case", Map.of("id", "42"));
        assertThat(result.isError()).isTrue();
        assertThat(text(result)).contains("must be a UUID");
        assertThat(text(call("get_table_schema", Map.of("database", "HR", "table", "NOPE")))).contains("not found");
    }

    @Test
    void rejectsAWrongKey() {
        try (McpSyncClient intruder = client("wrong")) {
            assertThatThrownBy(intruder::initialize).isInstanceOf(Exception.class);
        }
    }
}
