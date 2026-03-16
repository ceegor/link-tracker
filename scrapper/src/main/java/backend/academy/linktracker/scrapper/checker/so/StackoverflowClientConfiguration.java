package backend.academy.linktracker.scrapper.checker.so;

import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class StackoverflowClientConfiguration {

    @Bean
    RestClient stackoverflowRestClient(RestClient.Builder builder, StackoverflowProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.getReadTimeout());

        return builder.requestFactory(requestFactory)
                .baseUrl(properties.getApiBaseUrl())
                .build();
    }

    @Bean
    StackoverflowAuth stackoverflowAuth(StackoverflowProperties properties) {
        return new StackoverflowAuth(properties.getKey(), properties.getAccessToken());
    }

    public record StackoverflowAuth(String key, String accessToken) {}
}
