package backend.academy.linktracker.scrapper.configuration.publisher;

import backend.academy.linktracker.scrapper.bot.GrpcNotificationPublisher;
import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.properties.BotClientProperties;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "app.bot", name = "transport", havingValue = "GRPC")
public class GrpcNotificationPublisherConfiguration {

    @Bean(destroyMethod = "shutdownNow")
    public ManagedChannel botGrpcChannel(BotClientProperties props) {
        return ManagedChannelBuilder.forAddress(props.getGrpcHost(), props.getGrpcPort())
                .usePlaintext()
                .build();
    }

    @Bean
    public NotificationPublisher grpcNotificationPublisher(ManagedChannel botGrpcChannel) {
        return new GrpcNotificationPublisher(botGrpcChannel);
    }
}
