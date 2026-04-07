package backend.academy.linktracker.bot.telegram;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;

import backend.academy.linktracker.bot.command.CommandDispatcher;
import backend.academy.linktracker.bot.command.CommandRegistry;
import backend.academy.linktracker.bot.command.impl.StartCommand;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import backend.academy.linktracker.bot.scrapper.ScrapperClient;
import com.pengrad.telegrambot.TelegramBot;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.utility.TestcontainersConfiguration;
import org.wiremock.spring.EnableWireMock;

@SpringBootTest
@Import({TestcontainersConfiguration.class})
@ActiveProfiles("test")
@EnableWireMock
public class TelegramBotBlackboxTest {

    private static final Pattern TEXT_PARAM = Pattern.compile("(^|&)text=([^&]*)(&|$)");

    @Autowired
    TelegramBot telegramBot;

    @Autowired
    TelegramProperties telegramProperties;

    @Autowired
    TelegramUpdatesListener listener;

    @Autowired
    private CommandRegistry commandRegistry;

    @MockitoBean
    private ScrapperClient scrapperClient;

    @BeforeEach
    void setup() {
        telegramBot.setUpdatesListener(listener);
        doNothing().when(scrapperClient).registerChat(anyLong());
    }

    @AfterEach
    void cleanup() {
        telegramBot.removeGetUpdatesListener();
        reset();
    }

    @Test
    void startCommand_e2e() {
        assertCommandReply("start", "/start", 1L, 100L, 200L, StartCommand.WELCOME_MESSAGE);
    }

    @Test
    void helpCommand_e2e() {
        assertCommandReply("help", "/help", 2L, 101L, 201L, expectedHelpText());
    }

    @Test
    void unknownCommand_e2e() {
        assertCommandReply("unknown", "/something", 3L, 102L, 202L, CommandDispatcher.UNKNOWN_COMMAND_MESSAGE);
    }

    private void stubSendMessageOk() {
        stubFor(post(urlPathTemplate("/bot{token}/sendMessage"))
                .withPathParam("token", equalTo(telegramProperties.getToken()))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                    {"ok": true, "result": {"message_id": 1}}
                    """)));
    }

    private void stubGetUpdatesOnceThenEmpty(String scenario, String text, long updateId, long chatId, long userId) {
        stubFor(post(urlPathTemplate("/bot{token}/getUpdates"))
                .withPathParam("token", equalTo(telegramProperties.getToken()))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                    {
                      "ok": true,
                      "result": [
                        {
                          "update_id": %d,
                          "message": {
                            "message_id": 1,
                            "from": { "id": %d, "is_bot": false, "first_name": "Test" },
                            "chat": { "id": %d, "type": "private" },
                            "date": 1700000000,
                            "text": "%s"
                          }
                        }
                      ]
                    }
                    """.formatted(updateId, userId, chatId, escapeJson(text))))
                .willSetStateTo("EMPTY"));

        stubFor(post(urlPathTemplate("/bot{token}/getUpdates"))
                .withPathParam("token", equalTo(telegramProperties.getToken()))
                .inScenario(scenario)
                .whenScenarioStateIs("EMPTY")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                    { "ok": true, "result": [] }
                    """)));
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private void assertCommandReply(
            String scenario, String commandText, long updateId, long chatId, long userId, String expectedText) {
        stubSendMessageOk();
        stubGetUpdatesOnceThenEmpty(scenario, commandText, updateId, chatId, userId);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            var events = findAll(postRequestedFor(urlMatching("/bot[^/]+/sendMessage")));
            assertThat(events).isNotEmpty();

            var last = events.getLast();
            String body = last.getBodyAsString();

            assertThat(body).contains("chat_id=" + chatId);

            String actualText = extractDecodedText(body);
            assertThat(actualText).isEqualTo(expectedText);
        });
    }

    private static String extractDecodedText(String body) {
        var m = TEXT_PARAM.matcher(body);
        if (!m.find()) {
            return null;
        }
        return URLDecoder.decode(m.group(2), StandardCharsets.UTF_8);
    }

    private String expectedHelpText() {
        return commandRegistry.allSorted().stream()
                .map(c -> "/" + c.name() + " - " + c.description())
                .collect(Collectors.joining("\n"));
    }
}
