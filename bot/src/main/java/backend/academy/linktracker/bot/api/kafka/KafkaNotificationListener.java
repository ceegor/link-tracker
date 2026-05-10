package backend.academy.linktracker.bot.api.kafka;

import backend.academy.linktracker.bot.api.BotNotificationHandler;
import backend.academy.linktracker.bot.api.dto.BotNotification;
import backend.academy.linktracker.bot.api.validation.BotNotificationValidator;
import com.example.notification.BotNotificationEvent;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
    private final BotNotificationAvroMapper mapper;
    private final ProcessedKafkaEventRepository processedEvents;

    public KafkaNotificationListener(
            BotNotificationHandler handler,
            BotNotificationValidator validator,
            BotNotificationAvroMapper mapper,
            ProcessedKafkaEventRepository processedEvents) {
        this.handler = handler;
        this.validator = validator;
        this.mapper = mapper;
        this.processedEvents = processedEvents;
    }

    @Transactional
    @KafkaListener(topics = "${app.notifications.kafka.topic}")
    public void listen(ConsumerRecord<String, BotNotificationEvent> record) {
        UUID eventId = UUID.fromString(record.key());

        if (processedEvents.exists(eventId)) {
            log.atInfo().addKeyValue("eventId", eventId).log("Kafka notification already processed, skipping");
            return;
        }

        BotNotification notification = mapper.fromAvro(record.value());
        validator.validate(notification);

        log.atInfo()
                .addKeyValue("eventId", eventId)
                .addKeyValue("type", notification.type())
                .addKeyValue("tgChatIdsCount", notification.tgChatIds().size())
                .log("Received notification from Kafka");

        handler.handle(notification);
        processedEvents.save(eventId);
    }
}
