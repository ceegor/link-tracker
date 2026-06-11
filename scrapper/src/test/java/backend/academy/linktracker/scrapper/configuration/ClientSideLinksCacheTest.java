package backend.academy.linktracker.scrapper.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.support.SimpleValueWrapper;

public class ClientSideLinksCacheTest {

    @Test
    void get_returnsLocalValueWithoutCallingDelegateAgain() {
        Cache delegate = mock(Cache.class);
        ListLinksResponse firstResponse = response("https://github.com/user/repo");
        ListLinksResponse secondResponse = response("https://github.com/user/other-repo");

        when(delegate.getName()).thenReturn("links");
        when(delegate.get(1L))
                .thenReturn(new SimpleValueWrapper(firstResponse))
                .thenReturn(new SimpleValueWrapper(secondResponse));

        ClientSideLinksCache cache = new ClientSideLinksCache(delegate, "links::", properties());

        assertThat(cache.get(1L).get()).isEqualTo(firstResponse);
        assertThat(cache.get(1L).get()).isEqualTo(firstResponse);

        verify(delegate, times(1)).get(1L);
    }

    @Test
    void evictLocalByRedisKey_removesOnlyLocalValue() {
        Cache delegate = mock(Cache.class);
        ListLinksResponse firstResponse = response("https://github.com/user/repo");
        ListLinksResponse secondResponse = response("https://github.com/user/updated-repo");

        when(delegate.getName()).thenReturn("links");
        when(delegate.get(1L))
                .thenReturn(new SimpleValueWrapper(firstResponse))
                .thenReturn(new SimpleValueWrapper(secondResponse));

        ClientSideLinksCache cache = new ClientSideLinksCache(delegate, "links::", properties());

        assertThat(cache.get(1L).get()).isEqualTo(firstResponse);

        cache.evictLocalByRedisKey("links::1");

        assertThat(cache.get(1L).get()).isEqualTo(secondResponse);
        verify(delegate, times(2)).get(1L);
    }

    @Test
    void evict_removesLocalValueAndDelegatesEviction() {
        Cache delegate = mock(Cache.class);
        ListLinksResponse firstResponse = response("https://github.com/user/repo");
        ListLinksResponse secondResponse = response("https://github.com/user/updated-repo");

        when(delegate.getName()).thenReturn("links");
        when(delegate.get(1L))
                .thenReturn(new SimpleValueWrapper(firstResponse))
                .thenReturn(new SimpleValueWrapper(secondResponse));

        ClientSideLinksCache cache = new ClientSideLinksCache(delegate, "links::", properties());

        assertThat(cache.get(1L).get()).isEqualTo(firstResponse);

        cache.evict(1L);

        assertThat(cache.get(1L).get()).isEqualTo(secondResponse);
        verify(delegate).evict(1L);
        verify(delegate, times(2)).get(1L);
    }

    private static LinksCacheProperties properties() {
        LinksCacheProperties properties = new LinksCacheProperties();
        properties.setTtl(Duration.ofMinutes(5));
        properties.getClientSide().setMaxEntries(100);
        return properties;
    }

    private static ListLinksResponse response(String url) {
        LinkResponse link = new LinkResponse(1L, URI.create(url), List.of("work"), List.of());
        return new ListLinksResponse(List.of(link), 1);
    }
}
