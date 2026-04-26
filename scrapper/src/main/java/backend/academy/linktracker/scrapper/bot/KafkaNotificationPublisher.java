package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import java.util.concurrent.ExecutionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;

@Slf4j
public class KafkaNotificationPublisher implements NotificationPublisher {

    private final KafkaTemplate<String, BotNotification> kafkaTemplate;
    private final String topic;

    public KafkaNotificationPublisher(KafkaTemplate<String, BotNotification> kafkaTemplate, String topic) {
        log.info("Using Kafka notification publisher");
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publish(BotNotification notification) {
        String key = notification.tgChatIds().isEmpty()
                ? notification.type().name()
                : String.valueOf(notification.tgChatIds().getFirst());

        try {
            kafkaTemplate.send(topic, key, notification).get();

            log.atInfo()
                    .addKeyValue("topic", topic)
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
