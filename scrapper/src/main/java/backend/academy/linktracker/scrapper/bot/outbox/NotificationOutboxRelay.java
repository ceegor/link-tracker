package backend.academy.linktracker.scrapper.bot.outbox;

import backend.academy.linktracker.scrapper.bot.HttpNotificationPublisher;
import backend.academy.linktracker.scrapper.bot.KafkaNotificationSender;
import backend.academy.linktracker.scrapper.properties.OutboxProperties;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.bot", name = "transport", havingValue = "KAFKA", matchIfMissing = true)
public class NotificationOutboxRelay {

    private final OutboxProperties properties;
    private final NotificationOutboxRepository repository;
    private final KafkaNotificationSender sender;
    private final Optional<HttpNotificationPublisher> fallbackSender;

    public NotificationOutboxRelay(
            OutboxProperties properties,
            NotificationOutboxRepository repository,
            KafkaNotificationSender sender,
            Optional<HttpNotificationPublisher> fallbackSender) {
        this.properties = properties;
        this.repository = repository;
        this.sender = sender;
        this.fallbackSender = fallbackSender;
    }

    @Scheduled(fixedDelayString = "${app.outbox.interval:5s}")
    public void publishBatch() {
        if (!properties.isEnabled()) {
            return;
        }

        List<NotificationOutboxEntry> entries =
                repository.lockBatch(properties.getBatchSize(), properties.getMaxAttempts());

        for (NotificationOutboxEntry entry : entries) {
            try {
                sender.publish(entry.id(), entry.notification());
                repository.markSent(entry.id());
            } catch (Exception e) {
                log.atWarn()
                        .addKeyValue("eventId", entry.id())
                        .setCause(e)
                        .log("Failed to publish outbox notification to Kafka");

                if (fallbackSender.isPresent()) {
                    try {
                        fallbackSender.orElseThrow().publish(entry.notification());
                        repository.markSent(entry.id());
                        continue;
                    } catch (Exception fallbackError) {
                        log.atWarn()
                                .addKeyValue("eventId", entry.id())
                                .setCause(fallbackError)
                                .log("Failed to publish notification through HTTP fallback");
                    }
                }

                repository.markFailed(entry.id(), failureReason(e), properties.getMaxAttempts());
            }
        }
    }

    private static String failureReason(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            return e.getClass().getSimpleName();
        }
        return e.getClass().getSimpleName() + ": " + message;
    }
}
