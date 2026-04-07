package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.scrapper.bot.dto.LinkUpdate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
public class RestClientBotClient implements BotClient {

    private final RestClient client;

    public RestClientBotClient(RestClient client) {
        log.info("Using HTTP bot client");
        this.client = client;
    }

    @Override
    public void sendUpdate(LinkUpdate update) {
        try {
            client.post().uri("/updates").body(update).retrieve().toBodilessEntity();

            log.atInfo()
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("chatIdsCount", update.tgChatIds().size())
                    .log("Sent update to bot");
        } catch (RestClientResponseException ex) {
            log.atError()
                    .addKeyValue("status", ex.getStatusCode().value())
                    .addKeyValue("responseBody", ex.getResponseBodyAsString())
                    .log("Bot returned error for update");
            throw ex;
        }
    }
}
