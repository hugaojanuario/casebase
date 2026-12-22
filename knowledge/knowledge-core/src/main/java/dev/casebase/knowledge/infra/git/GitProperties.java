package dev.casebase.knowledge.infra.git;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** The token is only sent to "host", so a repository registered in another server never receives it. */
@ConfigurationProperties("casebase.git")
public record GitProperties(@DefaultValue("") String host, @DefaultValue("") String username,
        @DefaultValue("") String token, @DefaultValue List<String> allowedHosts,
        @DefaultValue("60s") Duration timeout) {

    public boolean allows(String candidate) {
        return candidate != null && hosts().contains(candidate.toLowerCase(Locale.ROOT));
    }

    public List<String> hosts() {
        return Stream.of(allowedHosts, List.of(host)).flatMap(Collection::stream).map(h -> h.strip().toLowerCase(Locale.ROOT))
            .filter(h -> !h.isEmpty()).distinct().toList();
    }

    public boolean hasToken() {
        return !host.isBlank() && !token.isBlank();
    }
}
