package backend.academy.linktracker.scrapper;

import com.redis.testcontainers.RedisContainer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    private static final RedisContainer VALKEY =
            new RedisContainer(DockerImageName.parse("valkey/valkey:8.0-alpine").asCompatibleSubstituteFor("redis"));

    @Bean(destroyMethod = "")
    @ServiceConnection
    PostgreSQLContainer<?> postgreSQLContainer() {
        return POSTGRES;
    }

    @Bean(destroyMethod = "")
    @ServiceConnection(name = "redis")
    RedisContainer redisContainer() {
        return VALKEY;
    }
}
