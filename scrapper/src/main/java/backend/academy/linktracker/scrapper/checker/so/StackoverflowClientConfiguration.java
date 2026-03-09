package backend.academy.linktracker.scrapper.checker.so;

import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class StackoverflowClientConfiguration {

    @Bean
    RestClient stackoverflowRestClient(RestClient.Builder builder, StackoverflowProperties properties) {
        return builder.baseUrl(properties.getApiBaseUrl()).build();
    }

    @Bean
    StackoverflowAuth stackoverflowAuth(StackoverflowProperties properties) {
        return new StackoverflowAuth(properties.getKey(), properties.getAccessToken());
    }

    public record StackoverflowAuth(String key, String accessToken) {}
}
