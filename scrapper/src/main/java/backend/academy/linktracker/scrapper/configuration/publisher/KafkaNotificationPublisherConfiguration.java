package backend.academy.linktracker.scrapper.configuration.publisher;

import backend.academy.linktracker.scrapper.bot.BotNotificationAvroMapper;
import backend.academy.linktracker.scrapper.bot.KafkaNotificationSender;
import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.bot.outbox.NotificationOutboxRepository;
import backend.academy.linktracker.scrapper.bot.outbox.OutboxNotificationPublisher;
import backend.academy.linktracker.scrapper.properties.BotClientProperties;
import com.example.notification.BotNotificationEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
@ConditionalOnProperty(prefix = "app.bot", name = "transport", havingValue = "KAFKA", matchIfMissing = true)
public class KafkaNotificationPublisherConfiguration {

    @Bean
    public NotificationPublisher outboxNotificationPublisher(NotificationOutboxRepository repository) {
        return new OutboxNotificationPublisher(repository);
    }

    @Bean
    public KafkaNotificationSender kafkaNotificationSender(
            KafkaTemplate<String, BotNotificationEvent> kafkaTemplate,
            BotClientProperties props,
            BotNotificationAvroMapper mapper) {
        return new KafkaNotificationSender(kafkaTemplate, props.getKafkaTopic(), mapper);
    }
}
