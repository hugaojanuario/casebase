package dev.casebase.commons.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ApiKeyFilterTest {

    final ApiKeyFilter filter = new ApiKeyFilter(new SecurityProperties(true, "secret"), key -> {
        if (key.equals("cb_down")) {
            throw new IllegalStateException("database down");
        }
        return key.equals("cb_ana") ? Optional.of("Ana") : Optional.empty();
    });

    @ParameterizedTest
    @CsvSource({
        "/cases,X-API-Key,secret,200",
        "/mcp,Authorization,Bearer secret,200",
        "/mcp,Authorization,Basic secret,401",
        "/cases,X-API-Key,wrong,401",
        "/cases,X-API-Key,cb_ana,200",
        "/cases,X-API-Key,cb_revoked,401",
        "/cases,X-API-Key,cb_down,503",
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
    void tellsWhoIsCalling() throws Exception {
        assertThat(callerWith("secret")).isEqualTo(new Caller("admin", true));
        assertThat(callerWith("cb_ana")).isEqualTo(new Caller("Ana", false));
        assertThat(CallerContext.current()).isNull();
    }

    Caller callerWith(String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/cases");
        request.addHeader(ApiKeyFilter.HEADER, key);
        AtomicReference<Caller> caller = new AtomicReference<>();
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> caller.set(CallerContext.current()));
        return caller.get();
    }

    @Test
    void refusesToStartWithoutAKey() {
        assertThatThrownBy(() -> new SecurityProperties(true, " ")).hasMessageContaining("CASEBASE_API_KEY");
    }
}
