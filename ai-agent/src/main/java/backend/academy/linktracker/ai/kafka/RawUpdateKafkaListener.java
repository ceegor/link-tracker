package backend.academy.linktracker.ai.kafka;

import backend.academy.linktracker.ai.domain.LinkUpdateProcessor;
import com.example.notification.BotNotificationEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RawUpdateKafkaListener {

    private final LinkUpdateProcessor processor;
    private final ProcessedUpdatePublisher publisher;

    public RawUpdateKafkaListener(LinkUpdateProcessor processor, ProcessedUpdatePublisher publisher) {
        this.processor = processor;
        this.publisher = publisher;
    }

    @KafkaListener(topics = "${app.ai-agent.kafka.input-topic}")
    public void listen(ConsumerRecord<String, BotNotificationEvent> record) {
        BotNotificationEvent event = record.value();

        log.atInfo()
                .addKeyValue("topic", record.topic())
                .addKeyValue("eventId", record.key())
                .addKeyValue("type", event == null ? null : event.getType())
                .log("Received raw update from Kafka");

        processor
                .process(event)
                .ifPresentOrElse(
                        processed -> publisher.publish(record.key(), processed),
                        () -> log.atInfo().addKeyValue("eventId", record.key()).log("Raw update was filtered out"));
    }
}
