package backend.academy.linktracker.bot.scrapper;

import backend.academy.linktracker.bot.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.bot.scrapper.dto.ApiErrorResponse;
import backend.academy.linktracker.bot.scrapper.dto.LinkResponse;
import backend.academy.linktracker.bot.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.bot.scrapper.dto.RemoveLinkRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
public class RestClientScrapperClient implements ScrapperClient {

    private static final String TG_CHAT_HEADER = "Tg-Chat-Id";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RestClient client;

    RestClientScrapperClient(RestClient client) {
        log.info("Using HTTP scrapper client");
        this.client = client;
    }

    @Override
    public void registerChat(long chatId) {
        try {
            client.post().uri("/tg-chat/{id}", chatId).retrieve().toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw toScrapperException(ex);
        }
    }

    @Override
    public ListLinksResponse getLinks(long chatId) {
        try {
            return client.get()
                    .uri("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(chatId))
                    .retrieve()
                    .body(ListLinksResponse.class);
        } catch (RestClientResponseException ex) {
            throw toScrapperException(ex);
        }
    }

    @Override
    public LinkResponse addLink(long chatId, AddLinkRequest request) {
        try {
            return client.post()
                    .uri("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(chatId))
                    .body(request)
                    .retrieve()
                    .body(LinkResponse.class);
        } catch (RestClientResponseException ex) {
            throw toScrapperException(ex);
        }
    }

    @Override
    public LinkResponse removeLink(long chatId, RemoveLinkRequest request) {
        try {
            return client.method(HttpMethod.DELETE)
                    .uri("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(chatId))
                    .body(request)
                    .retrieve()
                    .body(LinkResponse.class);
        } catch (RestClientResponseException ex) {
            throw toScrapperException(ex);
        }
    }

    private static ScrapperClientException toScrapperException(RestClientResponseException ex) {
        ApiErrorResponse error = null;
        try {
            byte[] bytes = ex.getResponseBodyAsByteArray();
            if (bytes != null && bytes.length > 0) {
                String body = new String(bytes, StandardCharsets.UTF_8);
                error = MAPPER.readValue(body, ApiErrorResponse.class);
            }
        } catch (Exception parseEx) {
            log.atWarn().setCause(parseEx).log("Failed to parse scrapper error response");
        }
        return new ScrapperClientException(ex.getStatusCode().value(), error, ex);
    }
}
