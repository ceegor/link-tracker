package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
public class HttpNotificationPublisher implements NotificationPublisher {

    private final RestClient client;

    public HttpNotificationPublisher(RestClient client) {
        log.info("Using HTTP notification publisher");
        this.client = client;
    }

    @Override
    public void publish(BotNotification notification) {
        try {
            client.post().uri("/notifications").body(notification).retrieve().toBodilessEntity();

            log.atInfo()
                    .addKeyValue("type", notification.type())
                    .addKeyValue("chatIdsCount", notification.tgChatIds().size())
                    .log("Published notification to bot");
        } catch (RestClientResponseException ex) {
            log.atError()
                    .addKeyValue("status", ex.getStatusCode().value())
                    .addKeyValue("responseBody", ex.getResponseBodyAsString())
                    .log("Bot returned error for notification");
            throw ex;
        }
    }
}
