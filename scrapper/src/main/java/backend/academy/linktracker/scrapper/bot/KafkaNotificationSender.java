package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import com.example.notification.BotNotificationEvent;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;

@Slf4j
public class KafkaNotificationSender {

    private final KafkaTemplate<String, BotNotificationEvent> kafkaTemplate;
    private final String topic;
    private final BotNotificationAvroMapper mapper;

    public KafkaNotificationSender(
            KafkaTemplate<String, BotNotificationEvent> kafkaTemplate, String topic, BotNotificationAvroMapper mapper) {
        log.info("Using Kafka notification publisher");
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.mapper = mapper;
    }

    public void publish(UUID eventId, BotNotification notification) {
        String key = eventId.toString();

        try {
            kafkaTemplate.send(topic, key, mapper.toAvro(notification)).get();

            log.atInfo()
                    .addKeyValue("topic", topic)
                    .addKeyValue("eventId", eventId)
                    .addKeyValue("type", notification.type())
                    .addKeyValue("chatIdsCount", notification.tgChatIds().size())
                    .log("Published notification to Kafka");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new KafkaException("Interrupted while publishing notification to Kafka", e);
        } catch (ExecutionException e) {
            throw new KafkaException("Failed to publish notification to Kafka", e);
        }
    }
}
