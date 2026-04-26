package backend.academy.linktracker.bot.api.kafka;

import backend.academy.linktracker.bot.api.BotNotificationHandler;
import backend.academy.linktracker.bot.api.dto.BotNotification;
import backend.academy.linktracker.bot.api.validation.BotNotificationValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(
        prefix = "app.notifications.kafka",
        name = "consumer-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class KafkaNotificationListener {

    private final BotNotificationHandler handler;
    private final BotNotificationValidator validator;

    public KafkaNotificationListener(BotNotificationHandler handler, BotNotificationValidator validator) {
        this.handler = handler;
        this.validator = validator;
    }

    @KafkaListener(topics = "${app.notifications.kafka.topic}")
    public void listen(BotNotification notification) {
        validator.validate(notification);

        log.atInfo()
                .addKeyValue("type", notification.type())
                .addKeyValue("tgChatIdsCount", notification.tgChatIds().size())
                .log("Received notification from Kafka");

        handler.handle(notification);
    }
}
