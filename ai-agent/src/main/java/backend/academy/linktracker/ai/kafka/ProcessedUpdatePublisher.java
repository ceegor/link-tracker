package backend.academy.linktracker.ai.kafka;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.BotNotificationEvent;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ProcessedUpdatePublisher {

    private final KafkaTemplate<String, BotNotificationEvent> kafkaTemplate;
    private final String outputTopic;

    public ProcessedUpdatePublisher(
            KafkaTemplate<String, BotNotificationEvent> kafkaTemplate, AiAgentProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.outputTopic = properties.getKafka().getOutputTopic();
    }

    public void publish(String key, BotNotificationEvent event) {
        String eventKey = key == null || key.isBlank() ? UUID.randomUUID().toString() : key;

        try {
            kafkaTemplate.send(outputTopic, eventKey, event).get();

            log.atInfo()
                    .addKeyValue("topic", outputTopic)
                    .addKeyValue("eventId", eventKey)
                    .addKeyValue("type", event.getType())
                    .addKeyValue("chatIdsCount", event.getTgChatIds().size())
                    .log("Published processed update to Kafka");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new KafkaException("Interrupted while publishing processed update", exception);
        } catch (ExecutionException exception) {
            throw new KafkaException("Failed to publish processed update", exception);
        }
    }
}
