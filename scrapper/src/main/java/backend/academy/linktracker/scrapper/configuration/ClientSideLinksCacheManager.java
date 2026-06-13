package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

public final class ClientSideLinksCacheManager implements CacheManager {

    private final CacheManager delegate;
    private final LinksCacheProperties properties;
    private final ConcurrentMap<String, Cache> caches = new ConcurrentHashMap<>();

    public ClientSideLinksCacheManager(CacheManager delegate, LinksCacheProperties properties) {
        this.delegate = delegate;
        this.properties = properties;
    }

    @Override
    public Cache getCache(String name) {
        Cache cache = delegate.getCache(name);
        if (cache == null || !LinksCacheConfiguration.LINKS_CACHE_NAME.equals(name)) {
            return cache;
        }

        return caches.computeIfAbsent(name, ignored -> new ClientSideLinksCache(cache, name + "::", properties));
    }

    @Override
    public Collection<String> getCacheNames() {
        return delegate.getCacheNames();
    }
}
