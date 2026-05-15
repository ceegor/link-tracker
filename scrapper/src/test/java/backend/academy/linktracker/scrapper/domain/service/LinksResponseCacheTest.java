package backend.academy.linktracker.scrapper.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

public class LinksResponseCacheTest {

    @Test
    void get_returnsLocalEntryWithoutCallingRedisOrLoaderAgain() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("links::1")).thenReturn(null);

        LinksResponseCache cache =
                new LinksResponseCache(redisTemplate, new ObjectMapper().findAndRegisterModules(), properties());

        AtomicInteger loaderCalls = new AtomicInteger();
        ListLinksResponse response = response("https://github.com/user/repo");

        ListLinksResponse first = cache.get(1L, () -> {
            loaderCalls.incrementAndGet();
            return response;
        });

        ListLinksResponse second = cache.get(1L, () -> {
            loaderCalls.incrementAndGet();
            return response("https://github.com/user/other-repo");
        });

        assertThat(second).isEqualTo(first);
        assertThat(loaderCalls.get()).isEqualTo(1);
        verify(valueOperations, times(1)).get("links::1");
        verify(valueOperations, times(1)).set(eq("links::1"), anyString(), eq(Duration.ofMinutes(5)));
    }

    @Test
    void evictLocalByKey_removesLocalEntry() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("links::1")).thenReturn(null);

        LinksResponseCache cache =
                new LinksResponseCache(redisTemplate, new ObjectMapper().findAndRegisterModules(), properties());

        AtomicInteger loaderCalls = new AtomicInteger();

        cache.get(1L, () -> {
            loaderCalls.incrementAndGet();
            return response("https://github.com/user/repo");
        });

        cache.evictLocalByKey("links::1");

        cache.get(1L, () -> {
            loaderCalls.incrementAndGet();
            return response("https://github.com/user/updated-repo");
        });

        assertThat(loaderCalls.get()).isEqualTo(2);
        verify(valueOperations, times(2)).get("links::1");
    }

    private static LinksCacheProperties properties() {
        LinksCacheProperties properties = new LinksCacheProperties();
        properties.setEnabled(true);
        properties.setTtl(Duration.ofMinutes(5));
        properties.getClientSide().setEnabled(true);
        properties.getClientSide().setMaxEntries(100);
        return properties;
    }

    private static ListLinksResponse response(String url) {
        LinkResponse link = new LinkResponse(1L, URI.create(url), List.of("work"), List.of());
        return new ListLinksResponse(List.of(link), 1);
    }
}
