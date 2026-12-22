package dev.casebase.commons.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/** Webhooks are left out because each one checks the signature of its sender. */
public class ApiKeyFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyFilter.class);
    public static final String HEADER = "X-API-Key";
    private static final String BEARER = "Bearer ";

    private final SecurityProperties properties;
    private final PersonalKeys personalKeys;

    /** Lazy because filters are created with the web server, before the database and the HTTP clients. */
    public ApiKeyFilter(SecurityProperties properties, @Lazy PersonalKeys personalKeys) {
        this.properties = properties;
        this.personalKeys = personalKeys;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        // Encoded or relative paths could look public here and resolve to a protected route later.
        if (path.contains("..") || path.contains("%") || path.contains(";") || path.contains("//")) {
            return false;
        }
        return path.equals("/actuator/health") || path.startsWith("/actuator/health/")
            || path.startsWith("/webhooks/")
            || path.equals("/swagger-ui.html") || path.startsWith("/swagger-ui/") || path.startsWith("/v3/api-docs");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Caller caller;
        try {
            caller = callerOf(keyOf(request));
        } catch (RuntimeException e) {
            log.warn("API key not checked: {}", e.toString());
            refuse(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, """
                {"status":503,"title":"Service Unavailable","detail":"The key could not be checked. Try again soon.",\
                "code":"key_check_unavailable"}""");
            return;
        }
        if (caller == null) {
            refuse(response, HttpServletResponse.SC_UNAUTHORIZED, """
                {"status":401,"title":"Unauthorized","detail":"Missing or invalid API key.","code":"unauthorized"}""");
            return;
        }
        CallerContext.set(caller);
        try {
            chain.doFilter(request, response);
        } finally {
            CallerContext.clear();
        }
    }

    private Caller callerOf(String key) {
        if (!properties.enabled() || matches(key)) {
            return Caller.INSTALLATION;
        }
        return key.startsWith(PersonalKeys.PREFIX)
            ? personalKeys.ownerOf(key).map(name -> new Caller(name, false)).orElse(null) : null;
    }

    private static void refuse(HttpServletResponse response, int status, String problem) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write(problem);
    }

    private static String keyOf(HttpServletRequest request) {
        String key = request.getHeader(HEADER);
        if (key != null) {
            return key;
        }
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        return authorization != null && authorization.startsWith(BEARER) ? authorization.substring(BEARER.length()) : "";
    }

    private boolean matches(String key) {
        return MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8),
            properties.apiKey().getBytes(StandardCharsets.UTF_8));
    }
}
