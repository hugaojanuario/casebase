package dev.casebase.triage.infra.llm;

import java.time.Duration;
import java.util.Optional;

import dev.casebase.commons.cache.TextCache;
import tools.jackson.databind.json.JsonMapper;

public class CachedLlmClient implements LlmClient {

    private static final String CACHE = "llm-answer";

    private final LlmClient client;
    private final TextCache cache;
    private final JsonMapper json;
    private final Duration ttl;

    public CachedLlmClient(LlmClient client, TextCache cache, JsonMapper json, Duration ttl) {
        this.client = client;
        this.cache = cache;
        this.json = json;
        this.ttl = ttl;
    }

    @Override
    public boolean enabled() {
        return client.enabled();
    }

    @Override
    public String model() {
        return client.model();
    }

    @Override
    public <T> LlmAnswer<T> ask(String prompt, Class<T> type) {
        String key = client.model() + '\n' + type.getName() + '\n' + prompt;
        Optional<String> cached = cache.get(CACHE, key);
        if (cached.isPresent()) {
            return new LlmAnswer<>(json.readValue(cached.get(), type), 0, 0, true);
        }
        LlmAnswer<T> answer = client.ask(prompt, type);
        cache.put(CACHE, key, json.writeValueAsString(answer.content()), ttl);
        return answer;
    }
}
