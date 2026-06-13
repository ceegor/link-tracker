package backend.academy.linktracker.bot.scrapper;

import backend.academy.linktracker.bot.metrics.BotMetrics;
import backend.academy.linktracker.bot.properties.ScrapperClientProperties;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.net.http.HttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class ScrapperClientConfiguration {

    @Bean
    public RestClient scrapperRestClient(RestClient.Builder builder, ScrapperClientProperties props) {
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
    @ConditionalOnProperty(prefix = "app.scrapper", name = "transport", havingValue = "HTTP", matchIfMissing = true)
    public ScrapperClient scrapperClient(RestClient scrapperRestClient, BotMetrics metrics) {
        return new RestClientScrapperClient(scrapperRestClient, metrics);
    }

    @Bean(destroyMethod = "shutdownNow")
    @ConditionalOnProperty(prefix = "app.scrapper", name = "transport", havingValue = "GRPC")
    public ManagedChannel scrapperGrpcChannel(ScrapperClientProperties props) {
        return ManagedChannelBuilder.forAddress(props.getGrpcHost(), props.getGrpcPort())
                .usePlaintext()
                .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "app.scrapper", name = "transport", havingValue = "GRPC")
    public ScrapperClient grpcScrapperClient(ManagedChannel scrapperGrpcChannel) {
        return new GrpcScrapperClient(scrapperGrpcChannel);
    }
}
