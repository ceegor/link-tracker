package backend.academy.linktracker.bot.api.kafka;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(
        prefix = "app.notifications.kafka",
        name = "consumer-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class SqlProcessedKafkaEventRepository implements ProcessedKafkaEventRepository {

    private final JdbcClient jdbcClient;

    public SqlProcessedKafkaEventRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public boolean exists(UUID eventId) {
        Boolean exists = jdbcClient
                .sql("""
                select exists(
                    select 1
                    from processed_kafka_events
                    where event_id = ?::uuid
                )
                """)
                .param(eventId.toString())
                .query(Boolean.class)
                .single();
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public void save(UUID eventId) {
        try {
            jdbcClient.sql("""
                        insert into processed_kafka_events(event_id)
                        values (?::uuid)
                        """).param(eventId.toString()).update();
        } catch (DuplicateKeyException ignored) {
            // Another consumer thread already recorded this event.
        }
    }
}
