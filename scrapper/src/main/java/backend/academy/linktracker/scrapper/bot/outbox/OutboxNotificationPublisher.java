package backend.academy.linktracker.scrapper.bot.outbox;

import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OutboxNotificationPublisher implements NotificationPublisher {

    private final NotificationOutboxRepository repository;

    public OutboxNotificationPublisher(NotificationOutboxRepository repository) {
        this.repository = repository;
        log.info("Using outbox notification publisher");
    }

    @Override
    public void publish(BotNotification notification) {
        repository.save(notification);
    }
}
