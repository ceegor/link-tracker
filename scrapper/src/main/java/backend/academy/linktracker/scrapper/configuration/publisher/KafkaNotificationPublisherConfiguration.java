package backend.academy.linktracker.scrapper.configuration.publisher;

import backend.academy.linktracker.scrapper.bot.BotNotificationAvroMapper;
import backend.academy.linktracker.scrapper.bot.HttpNotificationPublisher;
import backend.academy.linktracker.scrapper.bot.KafkaNotificationSender;
import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.bot.outbox.NotificationOutboxRepository;
import backend.academy.linktracker.scrapper.bot.outbox.OutboxNotificationPublisher;
import backend.academy.linktracker.scrapper.properties.BotClientProperties;
import com.example.notification.BotNotificationEvent;
import java.net.http.HttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.client.RestClient;

@Configuration
@ConditionalOnProperty(prefix = "app.bot", name = "transport", havingValue = "KAFKA", matchIfMissing = true)
public class KafkaNotificationPublisherConfiguration {

    @Bean
    @Primary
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

    @Bean
    @ConditionalOnProperty(
            prefix = "app.bot",
            name = "fallback-http-enabled",
            havingValue = "true",
            matchIfMissing = true)
    public RestClient fallbackBotRestClient(RestClient.Builder builder, BotClientProperties props) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(props.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(props.getReadTimeout());

        return builder.requestFactory(requestFactory)
                .baseUrl(props.getBaseUrl())
                .build();
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "app.bot",
            name = "fallback-http-enabled",
            havingValue = "true",
            matchIfMissing = true)
    public HttpNotificationPublisher fallbackHttpNotificationPublisher(RestClient fallbackBotRestClient) {
        return new HttpNotificationPublisher(fallbackBotRestClient);
    }
}
