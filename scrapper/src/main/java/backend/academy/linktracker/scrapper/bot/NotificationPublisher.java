package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.scrapper.bot.dto.BotNotification;

public interface NotificationPublisher {
    void publish(BotNotification notification);
}
