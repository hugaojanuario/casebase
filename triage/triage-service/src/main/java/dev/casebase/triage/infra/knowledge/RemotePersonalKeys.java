package dev.casebase.triage.infra.knowledge;

import java.time.Duration;
import java.util.Optional;

import dev.casebase.commons.cache.TextCache;
import dev.casebase.commons.security.ApiKeyFilter;
import dev.casebase.commons.security.PersonalKeys;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** knowledge-api owns the keys. A revoked one may still work here until its minute in the cache ends. */
@Component
public class RemotePersonalKeys implements PersonalKeys {

    private static final String CACHE = "access-key";
    private static final Duration TTL = Duration.ofMinutes(1);

    private record Owner(String name) {
    }

    private final RestClient http;
    private final TextCache cache;

    public RemotePersonalKeys(RestClient.Builder builder, KnowledgeProperties properties, TextCache cache) {
        this.http = builder.baseUrl(properties.url())
            .requestFactory(ClientHttpRequestFactoryBuilder.jdk().build(HttpClientSettings.defaults()
                .withConnectTimeout(properties.timeout()).withReadTimeout(properties.timeout())))
            .build();
        this.cache = cache;
    }

    @Override
    public Optional<String> ownerOf(String key) {
        try {
            return Optional.of(cache.get(CACHE, key, TTL, () -> http.get().uri("/access-keys/me")
                .header(ApiKeyFilter.HEADER, key).retrieve().body(Owner.class).name()));
        } catch (HttpClientErrorException.Unauthorized e) {
            return Optional.empty();
        }
    }
}
