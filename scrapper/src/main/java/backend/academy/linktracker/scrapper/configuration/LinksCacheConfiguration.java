package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
@ConditionalOnProperty(prefix = "app.cache.links", name = "enabled", havingValue = "true", matchIfMissing = true)
public class LinksCacheConfiguration {

    public static final String LINKS_CACHE_NAME = "links";

    @Bean
    CacheManager cacheManager(RedisConnectionFactory connectionFactory, LinksCacheProperties properties) {
        RedisCacheConfiguration cacheConfiguration = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(properties.getTtl())
                .disableCachingNullValues()
                .serializeKeysWith(SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(
                        SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(ListLinksResponse.class)));

        RedisCacheManager redisCacheManager = RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(cacheConfiguration)
                .withCacheConfiguration(LINKS_CACHE_NAME, cacheConfiguration)
                .build();

        if (!properties.getClientSide().isEnabled()) {
            return redisCacheManager;
        }

        return new ClientSideLinksCacheManager(redisCacheManager, properties);
    }
}
