package dev.casebase.commons.cache;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Optional;
import java.util.function.Supplier;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Losing the cache costs time, never an answer: any Redis failure counts as a miss. */
public class TextCache {

    private static final Logger log = LoggerFactory.getLogger(TextCache.class);

    private final StringRedisTemplate redis;
    private final MeterRegistry meters;
    private final boolean enabled;

    public TextCache(StringRedisTemplate redis, MeterRegistry meters, boolean enabled) {
        this.redis = redis;
        this.meters = meters;
        this.enabled = enabled;
    }

    public String get(String cache, String key, Duration ttl, Supplier<String> load) {
        return get(cache, key).orElseGet(() -> {
            String value = load.get();
            put(cache, key, value, ttl);
            return value;
        });
    }

    public Optional<String> get(String cache, String key) {
        if (!enabled) {
            return Optional.empty();
        }
        String result = "error";
        try {
            String value = redis.opsForValue().get(redisKey(cache, key));
            result = value == null ? "miss" : "hit";
            return Optional.ofNullable(value);
        } catch (DataAccessException e) {
            log.warn("Cache {} unavailable: {}", cache, e.getMessage());
            return Optional.empty();
        } finally {
            meters.counter("casebase.cache", "cache", cache, "result", result).increment();
        }
    }

    public void put(String cache, String key, String value, Duration ttl) {
        if (!enabled) {
            return;
        }
        try {
            redis.opsForValue().set(redisKey(cache, key), value, ttl);
        } catch (DataAccessException e) {
            log.warn("Cache {} not updated: {}", cache, e.getMessage());
        }
    }

    static String redisKey(String cache, String key) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return "casebase:" + cache + ':' + HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
