package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.bot.GrpcNotificationPublisher;
import backend.academy.linktracker.scrapper.bot.HttpNotificationPublisher;
import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.properties.BotClientProperties;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.net.http.HttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class NotificationPublisherConfiguration {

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
    @ConditionalOnProperty(prefix = "app.bot", name = "transport", havingValue = "HTTP", matchIfMissing = true)
    public NotificationPublisher httpNotificationPublisher(RestClient botRestClient) {
        return new HttpNotificationPublisher(botRestClient);
    }

    @Bean(destroyMethod = "shutdownNow")
    @ConditionalOnProperty(prefix = "app.bot", name = "transport", havingValue = "GRPC")
    public ManagedChannel botGrpcChannel(BotClientProperties props) {
        return ManagedChannelBuilder.forAddress(props.getGrpcHost(), props.getGrpcPort())
                .usePlaintext()
                .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "app.bot", name = "transport", havingValue = "GRPC")
    public NotificationPublisher grpcNotificationPublisher(ManagedChannel botGrpcChannel) {
        return new GrpcNotificationPublisher(botGrpcChannel);
    }
}
