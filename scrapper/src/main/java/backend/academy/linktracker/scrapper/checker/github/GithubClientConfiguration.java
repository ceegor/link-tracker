package backend.academy.linktracker.scrapper.checker.github;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import com.google.common.net.HttpHeaders;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class GithubClientConfiguration {

    @Bean
    RestClient githubRestClient(RestClient.Builder builder, GithubProperties githubProperties) {
        RestClient.Builder b = builder.baseUrl(githubProperties.getApiBaseUrl());
        String token = githubProperties.getToken();
        if (token != null && !token.isBlank() && !"dummy".equalsIgnoreCase(token)) {
            b.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return b.build();
    }
}
