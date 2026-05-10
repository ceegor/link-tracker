package backend.academy.linktracker.scrapper.bot.outbox;

import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import java.time.Instant;
import java.util.UUID;

public record NotificationOutboxEntry(
        UUID id,
        BotNotification notification,
        NotificationOutboxStatus status,
        int attemtps,
        String lastError,
        Instant createdAt,
        Instant updatedAt) {}
