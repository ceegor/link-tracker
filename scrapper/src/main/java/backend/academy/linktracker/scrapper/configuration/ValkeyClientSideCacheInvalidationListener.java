package backend.academy.linktracker.scrapper.configuration;

import static backend.academy.linktracker.scrapper.configuration.LinksCacheConfiguration.LINKS_CACHE_NAME;

import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.RedisClient;
import io.lettuce.core.TrackingArgs;
import io.lettuce.core.api.StatefulConnection;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.push.PushMessage;
import io.lettuce.core.cluster.RedisClusterClient;
import io.lettuce.core.cluster.api.StatefulRedisClusterConnection;
import io.lettuce.core.codec.StringCodec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(
        prefix = "app.cache.links",
        name = {"enabled", "client-side.enabled"},
        havingValue = "true",
        matchIfMissing = true)
public class ValkeyClientSideCacheInvalidationListener implements InitializingBean, DisposableBean {

    private static final String LINKS_CACHE_KEY_PREFIX = LINKS_CACHE_NAME + "::";

    private final LettuceConnectionFactory connectionFactory;
    private final CacheManager cacheManager;

    private StatefulConnection<String, String> trackingConnection;
    private ClientSideLinksCache linksCache;

    public ValkeyClientSideCacheInvalidationListener(
            LettuceConnectionFactory connectionFactory, CacheManager cacheManager) {
        this.connectionFactory = connectionFactory;
        this.cacheManager = cacheManager;
    }

    @Override
    public void afterPropertiesSet() {
        Cache cache = cacheManager.getCache(LINKS_CACHE_NAME);
        if (!(cache instanceof ClientSideLinksCache clientSideLinksCache)) {
            log.warn("Valkey client-side cache tracking is disabled: links cache is not client-side");
            return;
        }

        linksCache = clientSideLinksCache;

        try {
            enableClientSideTracking();
        } catch (RuntimeException ex) {
            linksCache.clearLocal();
            log.warn("Valkey client-side cache tracking is disabled", ex);
        }
    }

    @Override
    public void destroy() {
        if (trackingConnection != null) {
            trackingConnection.close();
        }
        if (linksCache != null) {
            linksCache.clearLocal();
        }
    }

    private void enableClientSideTracking() {
        AbstractRedisClient nativeClient = connectionFactory.getRequiredNativeClient();
        TrackingArgs trackingArgs = new TrackingArgs().enabled(true).bcast().prefixes(LINKS_CACHE_KEY_PREFIX);

        if (connectionFactory.isClusterAware()) {
            StatefulRedisClusterConnection<String, String> connection =
                    ((RedisClusterClient) nativeClient).connect(StringCodec.UTF8);
            connection.addListener((node, message) -> handleInvalidation(message));
            connection.sync().upstream().commands().clientTracking(trackingArgs);
            trackingConnection = connection;
        } else {
            StatefulRedisConnection<String, String> connection = ((RedisClient) nativeClient).connect(StringCodec.UTF8);
            connection.addListener(this::handleInvalidation);
            connection.sync().clientTracking(trackingArgs);
            trackingConnection = connection;
        }

        log.info("Valkey client-side cache tracking enabled for prefix {}", LINKS_CACHE_KEY_PREFIX);
    }

    private void handleInvalidation(PushMessage message) {
        if (!"invalidate".equalsIgnoreCase(message.getType()) || linksCache == null) {
            return;
        }

        List<Object> content = message.getContent(this::decode);
        if (content == null || content.isEmpty()) {
            linksCache.clearLocal();
            return;
        }

        content.forEach(this::evictContent);
    }

    private void evictContent(Object content) {
        if (content == null) {
            linksCache.clearLocal();
            return;
        }

        if (content instanceof ByteBuffer buffer) {
            linksCache.evictLocalByRedisKey(decode(buffer));
            return;
        }

        if (content instanceof Iterable<?> values) {
            values.forEach(this::evictContent);
            return;
        }

        linksCache.evictLocalByRedisKey(content.toString());
    }

    private String decode(ByteBuffer buffer) {
        ByteBuffer copy = buffer.asReadOnlyBuffer();
        byte[] bytes = new byte[copy.remaining()];
        copy.get(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
