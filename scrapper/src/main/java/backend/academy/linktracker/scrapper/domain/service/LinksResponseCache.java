package backend.academy.linktracker.scrapper.domain.service;

import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class LinksResponseCache {

    public static final String KEY_PREFIX = "links::";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final LinksCacheProperties properties;
    private final Clock clock;
    private final ConcurrentMap<Long, LocalEntry> localCache = new ConcurrentHashMap<>();

    public LinksResponseCache(
            StringRedisTemplate redisTemplate, ObjectMapper objectMapper, LinksCacheProperties properties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.clock = Clock.systemUTC();
    }

    public ListLinksResponse get(long chatId, Supplier<ListLinksResponse> loader) {
        if (!properties.isEnabled()) {
            return loader.get();
        }

        ListLinksResponse local = getFromLocal(chatId);
        if (local != null) {
            return local;
        }

        String key = key(chatId);
        String redisValue = redisTemplate.opsForValue().get(key);
        if (redisValue != null) {
            ListLinksResponse response = deserialize(redisValue);
            putLocal(chatId, response);
            return response;
        }

        ListLinksResponse response = loader.get();
        redisTemplate.opsForValue().set(key, serialize(response), properties.getTtl());
        putLocal(chatId, response);
        return response;
    }

    public void evict(long chatId) {
        localCache.remove(chatId);
        if (properties.isEnabled()) {
            redisTemplate.delete(key(chatId));
        }
    }

    public void evictLocalByKey(String key) {
        if (key == null) {
            evictALlLocal();
            return;
        }

        if (!key.startsWith(KEY_PREFIX)) {
            return;
        }

        try {
            localCache.remove(Long.parseLong(key.substring(KEY_PREFIX.length())));
        } catch (NumberFormatException ignored) {
            evictALlLocal();
        }
    }

    public void evictALlLocal() {
        localCache.clear();
    }

    private ListLinksResponse getFromLocal(long chatId) {
        if (!properties.getClientSide().isEnabled()) {
            return null;
        }

        LocalEntry entry = localCache.get(chatId);
        if (entry == null) {
            return null;
        }

        if (entry.expiresAt().isBefore(Instant.now(clock))) {
            localCache.remove(chatId, entry);
            return null;
        }

        return entry.response();
    }

    private void putLocal(long chatId, ListLinksResponse response) {
        if (!properties.getClientSide().isEnabled()) {
            return;
        }

        if (localCache.size() >= properties.getClientSide().getMaxEntries()) {
            localCache.clear();
        }

        localCache.put(chatId, new LocalEntry(response, Instant.now(clock).plus(properties.getTtl())));
    }

    private String serialize(ListLinksResponse response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize list cache response", ex);
        }
    }

    private ListLinksResponse deserialize(String value) {
        try {
            return objectMapper.readValue(value, ListLinksResponse.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize list cache response", ex);
        }
    }

    private static String key(long chatId) {
        return KEY_PREFIX + chatId;
    }

    private record LocalEntry(ListLinksResponse response, Instant expiresAt) {}
}
