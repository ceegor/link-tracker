package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.bot.BotClient;
import backend.academy.linktracker.scrapper.bot.RestClientBotClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class BotClientConfiguration {

    @Bean
    public RestClient botRestClient(RestClient.Builder builder,
                                    @Value("${app.bot.base-url}") String baseUrl) {
        return builder.baseUrl(baseUrl).build();
    }

    @Bean
    public BotClient botClient(RestClient botRestClient) {
        return new RestClientBotClient(botRestClient);
    }
}
