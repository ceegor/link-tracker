package backend.academy.linktracker.bot.scrapper;

import backend.academy.linktracker.bot.properties.ScrapperClientProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ScrapperClientConfiguration {

    @Bean
    public RestClient scrapperRestClient(RestClient.Builder builder, ScrapperClientProperties props) {
        return builder.baseUrl(props.getBaseUrl()).build();
    }

    @Bean
    public ScrapperClient scrapperClient(RestClient scrapperRestClient) {
        return new RestClientScrapperClient(scrapperRestClient);
    }
}
