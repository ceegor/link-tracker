package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import com.example.notification.BotNotificationEvent;
import com.example.notification.NotificationEventType;
import com.example.notification.NotificationPriority;
import org.springframework.stereotype.Component;

@Component
public class BotNotificationAvroMapper {

    public BotNotificationEvent toAvro(BotNotification notification) {
        return BotNotificationEvent.newBuilder()
                .setType(NotificationEventType.valueOf(notification.type().name()))
                .setText(notification.text())
                .setAuthor(notification.author())
                .setTgChatIds(notification.tgChatIds())
                .setPriority(NotificationPriority.MEDIUM)
                .build();
    }
}
