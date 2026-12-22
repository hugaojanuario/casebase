package dev.casebase.triage.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpRequest;
import java.util.Map;

import dev.casebase.commons.security.ApiKeyFilter;
import dev.casebase.triage.FakeChatModel;
import dev.casebase.triage.IntegrationTest;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

@IntegrationTest
class TriageMcpToolsTest {

    @LocalServerPort
    int port;
    @Autowired
    FakeChatModel model;

    McpSyncClient client() {
        return McpClient.sync(HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
            .requestBuilder(HttpRequest.newBuilder().header(ApiKeyFilter.HEADER, "test-key")).build()).build();
    }

    @Test
    void collectsTheEvidenceWithoutTheModel() {
        int calls = model.calls();
        try (McpSyncClient client = client()) {
            client.initialize();
            CallToolResult result = client.callTool(CallToolRequest.builder("get_ticket_context")
                .arguments(Map.of("description", "Export fails")).build());
            assertThat(((TextContent) result.content().getFirst()).text())
                .contains("\"stack\":\"JAVA\"", "Check the address", "ExportJob.java").doesNotContain("Button");
        }
        assertThat(model.calls()).isEqualTo(calls);
    }

    @Test
    void triagesATicket() {
        model.answer("{\"probableCause\":\"missing address\",\"suspectFiles\":[1],\"confidence\":0.5}");
        try (McpSyncClient client = client()) {
            client.initialize();
            CallToolResult result = client.callTool(CallToolRequest.builder("triage_ticket")
                .arguments(Map.of("description", "Export fails")).build());
            assertThat(((TextContent) result.content().getFirst()).text()).contains("missing address", "Exporter.java");
            assertThat(client.callTool(CallToolRequest.builder("triage_ticket").arguments(Map.of("description", " "))
                .build()).isError()).isTrue();
        }
    }
}
