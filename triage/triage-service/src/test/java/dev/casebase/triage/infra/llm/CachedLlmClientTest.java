package dev.casebase.triage.infra.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import dev.casebase.commons.cache.TextCache;
import dev.casebase.triage.domain.triage.service.Diagnosis;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class CachedLlmClientTest {

    @Test
    void aCachedAnswerUsesNoTokens() {
        LlmClient model = mock(LlmClient.class);
        TextCache cache = mock(TextCache.class);
        Diagnosis diagnosis = new Diagnosis("cause", List.of(1), 0.5);
        when(model.model()).thenReturn("m");
        when(model.ask("p", Diagnosis.class)).thenReturn(new LlmAnswer<>(diagnosis, 10, 5, false));
        when(cache.get(anyString(), anyString())).thenReturn(Optional.empty());
        LlmClient client = new CachedLlmClient(model, cache, JsonMapper.builder().build(), Duration.ofHours(1));

        assertThat(client.ask("p", Diagnosis.class).inputTokens()).isEqualTo(10);
        verify(cache).put(anyString(), contains("m\n"), contains("cause"), any());

        when(cache.get(anyString(), anyString())).thenReturn(Optional.of(JsonMapper.builder().build()
            .writeValueAsString(diagnosis)));
        assertThat(client.ask("p", Diagnosis.class)).isEqualTo(new LlmAnswer<>(diagnosis, 0, 0, true));
    }
}
