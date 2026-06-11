package backend.academy.linktracker.scrapper.configuration;

import static backend.academy.linktracker.scrapper.configuration.LinksCacheConfiguration.LINKS_CACHE_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

public class ClientSideLinksCacheManagerTest {

    @Test
    void getCache_wrapsOnlyLinksCache() {
        CacheManager delegate = mock(CacheManager.class);
        Cache linksCache = mock(Cache.class);
        Cache otherCache = mock(Cache.class);

        when(delegate.getCache(LINKS_CACHE_NAME)).thenReturn(linksCache);
        when(delegate.getCache("other")).thenReturn(otherCache);

        ClientSideLinksCacheManager cacheManager = new ClientSideLinksCacheManager(delegate, properties());

        Cache wrappedLinksCache = cacheManager.getCache(LINKS_CACHE_NAME);

        assertThat(wrappedLinksCache).isInstanceOf(ClientSideLinksCache.class);
        assertThat(cacheManager.getCache(LINKS_CACHE_NAME)).isSameAs(wrappedLinksCache);
        assertThat(cacheManager.getCache("other")).isSameAs(otherCache);
    }

    @Test
    void getCacheNames_returnsDelegateCacheNames() {
        CacheManager delegate = mock(CacheManager.class);
        when(delegate.getCacheNames()).thenReturn(Set.of(LINKS_CACHE_NAME));

        ClientSideLinksCacheManager cacheManager = new ClientSideLinksCacheManager(delegate, properties());

        assertThat(cacheManager.getCacheNames()).containsExactly(LINKS_CACHE_NAME);
    }

    private static LinksCacheProperties properties() {
        LinksCacheProperties properties = new LinksCacheProperties();
        properties.getClientSide().setMaxEntries(100);
        return properties;
    }
}
