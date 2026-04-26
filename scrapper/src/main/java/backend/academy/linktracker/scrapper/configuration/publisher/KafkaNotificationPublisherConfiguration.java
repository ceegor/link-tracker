package backend.academy.linktracker.scrapper.configuration.publisher;

import backend.academy.linktracker.scrapper.bot.KafkaNotificationPublisher;
import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.properties.BotClientProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
@ConditionalOnProperty(prefix = "app.bot", name = "transport", havingValue = "KAFKA", matchIfMissing = true)
public class KafkaNotificationPublisherConfiguration {

    @Bean
    public NotificationPublisher kafkaNotificationPublisher(
            KafkaTemplate<String, BotNotification> kafkaTemplate, BotClientProperties props) {
        return new KafkaNotificationPublisher(kafkaTemplate, props.getKafkaTopic());
    }
}
