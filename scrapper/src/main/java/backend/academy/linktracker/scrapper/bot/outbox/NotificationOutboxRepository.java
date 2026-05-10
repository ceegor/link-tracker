package backend.academy.linktracker.scrapper.bot.outbox;

import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import java.util.List;
import java.util.UUID;

public interface NotificationOutboxRepository {
    UUID save(BotNotification notification);

    List<NotificationOutboxEntry> lockBatch(int bathSize, int maxAttempts);

    void markSent(UUID id);

    void markFailed(UUID id, String error, int maxAttempts);
}
