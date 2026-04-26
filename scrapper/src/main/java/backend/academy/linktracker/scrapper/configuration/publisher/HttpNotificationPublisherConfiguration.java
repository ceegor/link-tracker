package backend.academy.linktracker.scrapper.configuration.publisher;

import backend.academy.linktracker.scrapper.bot.HttpNotificationPublisher;
import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.properties.BotClientProperties;
import java.net.http.HttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@ConditionalOnProperty(prefix = "app.bot", name = "transport", havingValue = "HTTP")
public class HttpNotificationPublisherConfiguration {

    @Bean
    public RestClient botRestClient(RestClient.Builder builder, BotClientProperties botClientProperties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(botClientProperties.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(botClientProperties.getReadTimeout());

        return builder.requestFactory(requestFactory)
                .baseUrl(botClientProperties.getBaseUrl())
                .build();
    }

    @Bean
    public NotificationPublisher httpNotificationPublisher(RestClient botRestClient) {
        return new HttpNotificationPublisher(botRestClient);
    }
}
