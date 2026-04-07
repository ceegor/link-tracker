package backend.academy.linktracker.scrapper.checker.so;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.net.URI;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

public class StackoverflowLinkCheckerTest {

    @RegisterExtension
    static WireMockExtension wireMock =
            WireMockExtension.newInstance().options(options().dynamicPort()).build();

    private StackoverflowLinkChecker checker;

    @BeforeEach
    void setUp() {
        RestClient restClient = RestClient.builder()
                .baseUrl(wireMock.getRuntimeInfo().getHttpBaseUrl())
                .build();

        StackoverflowClientConfiguration.StackoverflowAuth auth =
                new StackoverflowClientConfiguration.StackoverflowAuth("test-key", "test-token");
        checker = new StackoverflowLinkChecker(restClient, auth);
    }

    @Test
    void supportsStackoverflowQuestionUrl() {
        assertThat(checker.supports(URI.create("https://stackoverflow.com/questions/12345678/example-question")))
                .isTrue();
    }

    @Test
    void doesNotSupportStackoverflowQuestionUrl() {
        assertThat(checker.supports(URI.create("https://example.com/questions/12345678/example-question")))
                .isFalse();
    }

    @Test
    void fetchLastUpdated_returnsLastActivityDate() {
        wireMock.stubFor(get(urlPathEqualTo("/questions/12345678"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .withQueryParam("key", equalTo("test-key"))
                .withQueryParam("access_token", equalTo("test-token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                    {
                        "items": [
                            {
                                "last_activity_date": 1741515330
                            }
                        ]
                    }
                    """)));

        Instant result =
                checker.fetchLastUpdated(URI.create("https://stackoverflow.com/questions/12345678/example-question"));

        assertThat(result).isEqualTo(Instant.ofEpochSecond(1741515330));
    }

    @Test
    void fetchLastUpdated_returnsEpochWhenItemsEmpty() {
        wireMock.stubFor(get(urlPathEqualTo("/questions/12345678"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .withQueryParam("key", equalTo("test-key"))
                .withQueryParam("access_token", equalTo("test-token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                             {
                               "items": []
                             }
                          """)));

        Instant result =
                checker.fetchLastUpdated(URI.create("https://stackoverflow.com/questions/12345678/example-question"));

        assertThat(result).isEqualTo(Instant.EPOCH);
    }
}
