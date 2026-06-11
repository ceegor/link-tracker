package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import com.google.common.cache.CacheBuilder;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import org.springframework.cache.Cache;
import org.springframework.cache.support.SimpleValueWrapper;

public class ClientSideLinksCache implements Cache {

    private final Cache delegate;
    private final com.google.common.cache.Cache<Object, Object> localCache;
    private final String redisKeyPrefix;

    public ClientSideLinksCache(Cache delegate, String redisKeyPrefix, LinksCacheProperties properties) {
        this.delegate = delegate;
        this.redisKeyPrefix = redisKeyPrefix;
        this.localCache = CacheBuilder.newBuilder()
                .maximumSize(properties.getClientSide().getMaxEntries())
                .expireAfterWrite(properties.getTtl().toNanos(), TimeUnit.NANOSECONDS)
                .build();
    }

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public Object getNativeCache() {
        return localCache;
    }

    @Override
    public ValueWrapper get(Object key) {
        Object value = localCache.getIfPresent(key);
        if (value != null) {
            return new SimpleValueWrapper(value);
        }

        ValueWrapper wrapper = delegate.get(key);
        if (wrapper != null && wrapper.get() != null) {
            localCache.put(key, Objects.requireNonNull(wrapper.get()));
        }

        return wrapper;
    }

    @Override
    public <T> T get(Object key, Class<T> type) {
        Object value = localCache.getIfPresent(key);
        if (value != null) {
            return castValue(key, value, type);
        }

        T delegateValue = delegate.get(key, type);
        if (delegateValue != null) {
            localCache.put(key, delegateValue);
        }

        return delegateValue;
    }

    @Override
    public <T> T get(Object key, Callable<T> valueLoader) {
        Object value = localCache.getIfPresent(key);
        if (value != null) {
            @SuppressWarnings("unchecked")
            T typedValue = (T) value;
            return typedValue;
        }

        T loadedValue = delegate.get(key, valueLoader);
        if (loadedValue != null) {
            localCache.put(key, loadedValue);
        }
        return loadedValue;
    }

    @Override
    public void put(Object key, Object value) {
        delegate.put(key, value);
        if (value == null) {
            localCache.invalidate(key);
        } else {
            localCache.put(key, value);
        }
    }

    @Override
    public ValueWrapper putIfAbsent(Object key, Object value) {
        ValueWrapper existing = get(key);
        if (existing != null) {
            return existing;
        }

        ValueWrapper previous = delegate.putIfAbsent(key, value);
        if (previous == null) {
            localCache.put(key, value);
        } else if (previous.get() != null) {
            localCache.put(key, previous.get());
        }
        return previous;
    }

    @Override
    public void evict(Object key) {
        localCache.invalidate(key);
        delegate.evict(key);
    }

    @Override
    public boolean evictIfPresent(Object key) {
        localCache.invalidate(key);
        return delegate.evictIfPresent(key);
    }

    @Override
    public void clear() {
        localCache.invalidateAll();
        delegate.clear();
    }

    @Override
    public boolean invalidate() {
        localCache.invalidateAll();
        return delegate.invalidate();
    }

    public void evictLocalByRedisKey(String redisKey) {
        if (redisKey == null) {
            clearLocal();
            return;
        }
        if (!redisKey.startsWith(redisKeyPrefix)) {
            return;
        }

        String cacheKey = redisKey.substring(redisKeyPrefix.length());
        localCache.invalidate(cacheKey);

        try {
            localCache.invalidate(Long.valueOf(cacheKey));
        } catch (NumberFormatException ignored) {
            clearLocal();
        }
    }

    public void clearLocal() {
        localCache.invalidateAll();
    }

    private static <T> T castValue(Object key, Object value, Class<T> type) {
        if (type == null) {
            @SuppressWarnings("unchecked")
            T typedValue = (T) value;
            return typedValue;
        }

        if (!type.isInstance(value)) {
            throw new IllegalStateException("Cached value for key " + key + " is not of required type " + type);
        }

        return type.cast(value);
    }
}
