package backend.academy.linktracker.scrapper.configuration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.support.NoOpCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "app.cache.links", name = "enabled", havingValue = "false")
public class NoOpLinksCacheConfiguration {

    @Bean
    CacheManager cacheManager() {
        return new NoOpCacheManager();
    }
}
