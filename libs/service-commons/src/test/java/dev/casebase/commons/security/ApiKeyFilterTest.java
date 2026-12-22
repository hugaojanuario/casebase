package dev.casebase.commons.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ApiKeyFilterTest {

    final ApiKeyFilter filter = new ApiKeyFilter(new SecurityProperties(true, "secret"));

    @ParameterizedTest
    @CsvSource({
        "/cases,X-API-Key,secret,200",
        "/mcp,Authorization,Bearer secret,200",
        "/mcp,Authorization,Basic secret,401",
        "/cases,X-API-Key,wrong,401",
        "/cases,X-Other,secret,401",
        "/actuator/health,X-Other,none,200",
        "/actuator/metrics,X-Other,none,401",
        "/actuator/healthz,X-Other,none,401",
        "/webhooks/github,X-Other,none,200",
        "/webhooks/../cases,X-Other,none,401",
        "/swagger-ui/../cases,X-Other,none,401",
    })
    void requiresTheKey(String path, String header, String value, int expected) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.addHeader(header, value);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(expected);
    }

    @Test
    void refusesToStartWithoutAKey() {
        assertThatThrownBy(() -> new SecurityProperties(true, " ")).hasMessageContaining("CASEBASE_API_KEY");
    }
}
