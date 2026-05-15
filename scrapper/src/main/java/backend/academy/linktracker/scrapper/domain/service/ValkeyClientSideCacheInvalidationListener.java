package backend.academy.linktracker.scrapper.domain.service;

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

    private final LettuceConnectionFactory connectionFactory;
    private final LinksResponseCache linksResponseCache;

    private StatefulConnection<String, String> trackingConnection;

    public ValkeyClientSideCacheInvalidationListener(
            LettuceConnectionFactory connectionFactory, LinksResponseCache linksResponseCache) {
        this.connectionFactory = connectionFactory;
        this.linksResponseCache = linksResponseCache;
    }

    @Override
    public void afterPropertiesSet() {
        try {
            enableClientSideTracking();
        } catch (RuntimeException ex) {
            log.warn("Valkey client-side cache tracking is disabled", ex);
        }
    }

    @Override
    public void destroy() {
        if (trackingConnection != null) {
            trackingConnection.close();
        }
    }

    private void enableClientSideTracking() {
        AbstractRedisClient nativeClient = connectionFactory.getRequiredNativeClient();
        TrackingArgs trackingArgs = new TrackingArgs().enabled(true).bcast().prefixes(LinksResponseCache.KEY_PREFIX);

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

        log.info("Valkey client-side cache tracking enabled for prefix {}", LinksResponseCache.KEY_PREFIX);
    }

    private void handleInvalidation(PushMessage message) {
        if (!"invalidate".equalsIgnoreCase(message.getType())) {
            return;
        }

        List<Object> content = message.getContent(this::decode);
        if (content.isEmpty()) {
            linksResponseCache.evictALlLocal();
            return;
        }
        content.forEach(this::evictContent);
    }

    private void evictContent(Object content) {
        if (content == null) {
            linksResponseCache.evictALlLocal();
            return;
        }

        if (content instanceof ByteBuffer buffer) {
            linksResponseCache.evictLocalByKey(decode(buffer));
            return;
        }

        if (content instanceof Iterable<?> values) {
            values.forEach(this::evictContent);
            return;
        }

        linksResponseCache.evictLocalByKey(content.toString());
    }

    private String decode(ByteBuffer buffer) {
        ByteBuffer copy = buffer.asReadOnlyBuffer();
        byte[] bytes = new byte[copy.remaining()];
        copy.get(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
