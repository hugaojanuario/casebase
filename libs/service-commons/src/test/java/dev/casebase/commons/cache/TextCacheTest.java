package dev.casebase.commons.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class TextCacheTest {

    static final Duration TTL = Duration.ofMinutes(1);

    final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    final ValueOperations<String, String> values = mock(ValueOperations.class);
    final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    final TextCache cache = new TextCache(redis, meters, true);

    @BeforeEach
    void redis() {
        when(redis.opsForValue()).thenReturn(values);
    }

    @Test
    void loadsOnlyWhatIsMissing() {
        assertThat(cache.get("c", "key", TTL, () -> "loaded")).isEqualTo("loaded");
        verify(values).set(eq(TextCache.redisKey("c", "key")), eq("loaded"), eq(TTL));

        when(values.get(TextCache.redisKey("c", "key"))).thenReturn("cached");
        assertThat(cache.get("c", "key", TTL, () -> "loaded")).isEqualTo("cached");
        assertThat(meters.counter("casebase.cache", "cache", "c", "result", "hit").count()).isEqualTo(1);
    }

    @Test
    void redisDownIsAMiss() {
        when(values.get(anyString())).thenThrow(new RedisConnectionFailureException("down"));
        doThrow(new RedisConnectionFailureException("down")).when(values).set(anyString(), any(), any(Duration.class));
        assertThat(cache.get("c", "key", TTL, () -> "loaded")).isEqualTo("loaded");
    }

    @Test
    void disabledNeverTouchesRedis() {
        assertThat(new TextCache(redis, meters, false).get("c", "key", TTL, () -> "loaded")).isEqualTo("loaded");
        verifyNoInteractions(redis);
    }
}
