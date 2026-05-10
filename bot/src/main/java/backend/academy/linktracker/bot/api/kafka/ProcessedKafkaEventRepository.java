package backend.academy.linktracker.bot.api.kafka;

import java.util.UUID;

public interface ProcessedKafkaEventRepository {

    boolean exists(UUID eventId);

    void save(UUID eventId);
}
