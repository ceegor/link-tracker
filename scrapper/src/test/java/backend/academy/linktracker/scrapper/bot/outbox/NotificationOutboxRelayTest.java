package backend.academy.linktracker.scrapper.bot.outbox;

import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.bot.HttpNotificationPublisher;
import backend.academy.linktracker.scrapper.bot.KafkaNotificationSender;
import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.bot.dto.NotificationType;
import backend.academy.linktracker.scrapper.properties.OutboxProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NotificationOutboxRelayTest {

    private OutboxProperties properties;
    private NotificationOutboxRepository repository;
    private KafkaNotificationSender sender;
    private NotificationOutboxRelay relay;

    @BeforeEach
    void setUp() {
        properties = new OutboxProperties();
        properties.setEnabled(true);
        properties.setInterval(Duration.ofSeconds(1));
        properties.setBatchSize(10);
        properties.setMaxAttempts(3);

        repository = mock(NotificationOutboxRepository.class);
        sender = mock(KafkaNotificationSender.class);

        relay = new NotificationOutboxRelay(properties, repository, sender, Optional.empty());
    }

    @Test
    void publishBatch_whenDisabled_doesNothing() {
        properties.setEnabled(false);

        relay.publishBatch();

        verifyNoInteractions(repository);
        verifyNoInteractions(sender);
    }

    @Test
    void publishBatch_sendsEntriesAndMarksThemSent() {
        UUID eventId = UUID.randomUUID();
        BotNotification notification =
                new BotNotification(NotificationType.LINK_UPDATE, "Outbox update", List.of(100L));

        NotificationOutboxEntry entry = entry(eventId, notification, 1);

        when(repository.lockBatch(10, 3)).thenReturn(List.of(entry));

        relay.publishBatch();

        verify(repository).lockBatch(10, 3);
        verify(sender).publish(eventId, notification);
        verify(repository).markSent(eventId);
        verify(repository, never()).markFailed(any(), any(), anyInt());
    }

    @Test
    void publishBatch_whenSenderFails_marksEntryFailed() {
        UUID eventId = UUID.randomUUID();
        BotNotification notification =
                new BotNotification(NotificationType.LINK_UPDATE, "Outbox update", List.of(100L));

        NotificationOutboxEntry entry = entry(eventId, notification, 1);

        when(repository.lockBatch(10, 3)).thenReturn(List.of(entry));
        doThrow(new RuntimeException("Kafka unavailable")).when(sender).publish(eventId, notification);

        relay.publishBatch();

        verify(repository).lockBatch(10, 3);
        verify(sender).publish(eventId, notification);
        verify(repository).markFailed(eq(eventId), contains("Kafka unavailable"), eq(3));
        verify(repository, never()).markSent(any());
    }

    @Test
    void publishBatch_whenKafkaFails_usesHttpFallbackAndMarksEntrySent() {
        UUID eventId = UUID.randomUUID();
        BotNotification notification =
                new BotNotification(NotificationType.LINK_UPDATE, "Fallback update", List.of(100L));

        NotificationOutboxEntry entry = entry(eventId, notification, 1);
        HttpNotificationPublisher fallbackSender = mock(HttpNotificationPublisher.class);
        NotificationOutboxRelay relayWithFallback =
                new NotificationOutboxRelay(properties, repository, sender, Optional.of(fallbackSender));

        when(repository.lockBatch(10, 3)).thenReturn(List.of(entry));
        doThrow(new RuntimeException("Kafka unavailable")).when(sender).publish(eventId, notification);

        relayWithFallback.publishBatch();

        verify(sender).publish(eventId, notification);
        verify(fallbackSender).publish(notification);
        verify(repository).markSent(eventId);
        verify(repository, never()).markFailed(any(), any(), anyInt());
    }

    private static NotificationOutboxEntry entry(UUID eventId, BotNotification notification, int attempts) {
        Instant now = Instant.parse("2026-05-10T10:00:00Z");
        return new NotificationOutboxEntry(
                eventId, notification, NotificationOutboxStatus.PROCESSING, attempts, null, now, now);
    }
}
