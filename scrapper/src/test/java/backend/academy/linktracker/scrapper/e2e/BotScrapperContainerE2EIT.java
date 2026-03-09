package backend.academy.linktracker.scrapper.e2e;

import org.junit.jupiter.api.BeforeEach;
import org.testcontainers.junit.jupiter.Testcontainers;
import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import com.github.tomakehurst.wiremock.client.WireMock;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Container;

@Testcontainers
public class BotScrapperContainerE2EIT {

    private static Network NETWORK = Network.newNetwork();

    private static Path BOT_DIR = Path.of("..", "bot").toAbsolutePath().normalize();
    private static Path SCRAPPER_DIR = Path.of(".").toAbsolutePath().normalize();

    private static ImageFromDockerfile BOT_IMAGE = new ImageFromDockerfile()
        .withFileFromPath(".", BOT_DIR);

    private static ImageFromDockerfile SCRAPPER_IMAGE = new ImageFromDockerfile()
        .withFileFromPath(".", SCRAPPER_DIR);

    @Container
    final GenericContainer<?> wiremock =
        new GenericContainer<>("wiremock/wiremock:3.9.1")
            .withNetwork(NETWORK)
            .withNetworkAliases("wiremock")
            .withExposedPorts(8080);

    @Container
    final GenericContainer<?> bot =
        new GenericContainer<>(BOT_IMAGE)
            .withNetwork(NETWORK)
            .withNetworkAliases("bot")
            .withExposedPorts(8080)
            .withEnv("SERVER_PORT", "8080")
            .withEnv("APP_TELEGRAM_URL", "http://wiremock:8080/bot")
            .withEnv("TELEGRAM_TOKEN", "test-token")
            .withEnv("APP_TELEGRAM_POLLING_ENABLED", "false")
            .withEnv("APP_TELEGRAM_COMMANDS_MENU_ENABLED", "false")
            .withEnv("SCRAPPER_BASE_URL", "http://scrapper:8081");

    @Container
    final GenericContainer<?> scrapper =
        new GenericContainer<>(SCRAPPER_IMAGE)
            .withNetwork(NETWORK)
            .withNetworkAliases("scrapper")
            .withExposedPorts(8081)
            .withEnv("SERVER_PORT", "8081")
            .withEnv("BOT_BASE_URL", "http://bot:8080")
            .withEnv("APP_SCHEDULER_ENABLED", "true")
            .withEnv("APP_SCHEDULER_INTERVAL", "500ms")
            .withEnv("GITHUB_API_BASE_URL", "http://wiremock:8080")
            .withEnv("GITHUB_TOKEN", "dummy")
            .withEnv("STACKOVERFLOW_API_BASE_URL", "http://wiremock:8080")
            .withEnv("STACKOVERFLOW_KEY", "dummy")
            .withEnv("STACKOVERFLOW_ACCESS_KEY", "dummy");

    @BeforeEach
    void setUpWiremock() {
        WireMock.configureFor("localhost", wiremock.getMappedPort(8080));
        WireMock.reset();
        stubFor(post(urlEqualTo("/bottest-token/sendMessage"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                    {
                        "ok": true,
                        "result": {
                            "message_id": 1
                        }
                    }
                    """)));

        stubFor(get(urlEqualTo("/repos/user/repo"))
            .inScenario("github-updates")
            .whenScenarioStateIs(STARTED)
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                    {
                        "pushed_at": "2025-03-09T10:00:00Z",
                        "updated_at": "2025-03-09T10:00:00Z"
                    }
                    """))
            .willSetStateTo("UPDATED"));

        stubFor(get(urlEqualTo("/repos/user/repo"))
            .inScenario("github-updates")
            .whenScenarioStateIs("UPDATED")
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                    {
                        "pushed_at": "2025-03-09T11:00:00Z",
                        "updated_at": "2025-03-09T11:00:00Z"
                    }
                    """)));
    }

    @Test
    void schedulerSendsUpdateFromScrapperToBotAndTelegram() {
        RestClient scrapperClient = RestClient.builder()
            .baseUrl("http://localhost:" + scrapper.getMappedPort(8081))
            .build();

        scrapperClient.post()
            .uri("/tg-chat/{id}", 1L)
            .retrieve()
            .toBodilessEntity();

        scrapperClient.post()
            .uri("/links")
            .header("Tg-Chat-Id", "1")
            .contentType(MediaType.APPLICATION_JSON)
            .body(new AddLinkRequest(
                URI.create("https://github.com/user/repo"),
                List.of("work"),
                List.of()))
            .retrieve()
            .toBodilessEntity();

        await().atMost(Duration.ofSeconds(10))
            .untilAsserted(() -> verify(postRequestedFor(urlEqualTo("/bottest-token/sendMessage"))
                .withRequestBody(containing("chat_id=1"))));
    }

    @Test
    void schedulerSendsUpdateOnlyToSubscribedChat() {
        RestClient scrapperClient = RestClient.builder()
            .baseUrl("http://localhost:" + scrapper.getMappedPort(8081))
            .build();

        scrapperClient.post()
            .uri("/tg-chat/{id}", 101L)
            .retrieve()
            .toBodilessEntity();

        scrapperClient.post()
            .uri("/tg-chat/{id}", 102L)
            .retrieve()
            .toBodilessEntity();

        scrapperClient.post()
            .uri("/links")
            .header("Tg-Chat-Id", "101")
            .contentType(MediaType.APPLICATION_JSON)
            .body(new AddLinkRequest(
                URI.create("https://github.com/user/repo"),
                List.of("work"),
                List.of()
            ))
            .retrieve()
            .toBodilessEntity();

        await()
            .atMost(Duration.ofSeconds(10))
            .untilAsserted(() ->
                verify(postRequestedFor(urlEqualTo("/bottest-token/sendMessage"))
                    .withRequestBody(containing("chat_id=101"))));

        verify(0, postRequestedFor(urlEqualTo("/bottest-token/sendMessage"))
            .withRequestBody(containing("chat_id=102")));
    }
}
