package backend.academy.linktracker.scrapper.checker.github;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import com.google.common.net.HttpHeaders;
import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class GithubClientConfiguration {

    @Bean
    RestClient githubRestClient(RestClient.Builder builder, GithubProperties githubProperties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(githubProperties.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(githubProperties.getReadTimeout());

        RestClient.Builder b = builder.requestFactory(requestFactory).baseUrl(githubProperties.getApiBaseUrl());

        String token = githubProperties.getToken();
        if (token != null && !token.isBlank() && !"dummy".equalsIgnoreCase(token)) {
            b.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return b.build();
    }
}
