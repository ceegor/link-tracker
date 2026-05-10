package backend.academy.linktracker.bot.api.kafka;

import backend.academy.linktracker.bot.api.dto.BotNotification;
import backend.academy.linktracker.bot.api.dto.NotificationType;
import com.example.notification.BotNotificationEvent;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BotNotificationAvroMapper {

    public BotNotification fromAvro(BotNotificationEvent event) {
        return new BotNotification(
                NotificationType.valueOf(event.getType().name()), event.getText(), List.copyOf(event.getTgChatIds()));
    }
}
