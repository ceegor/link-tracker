package backend.academy.linktracker.scrapper.checker.so;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
    void check_returnsNewAnswer() {
        stubQuestionDetails();
        stubAnswers("""
            {
              "items": [
                {
                  "body": "<p>Use streams</p>",
                  "creation_date": 1741515330,
                  "last_activity_date": 1741515330,
                  "owner": {
                    "display_name": "Alice"
                  }
                }
              ]
            }
            """);
        stubComments("""
            {
              "items": []
            }
            """);

        var result = checker.check(
                URI.create("https://stackoverflow.com/questions/12345678/example-question"),
                Instant.ofEpochSecond(1741510000));

        assertThat(result.lastUpdated()).isEqualTo(Instant.ofEpochSecond(1741515330));
        assertThat(result.updates()).hasSize(1);
        assertThat(result.updates().getFirst().eventType()).isEqualTo("Новый ответ");
        assertThat(result.updates().getFirst().title()).isEqualTo("How to write Java streams?");
        assertThat(result.updates().getFirst().author()).isEqualTo("Alice");
        assertThat(result.updates().getFirst().preview()).isEqualTo("<p>Use streams</p>");
    }

    @Test
    void check_returnsNewComment() {
        stubQuestionDetails();
        stubAnswers("""
            {
              "items": []
            }
            """);
        stubComments("""
            {
              "items": [
                {
                  "body": "<p>This is a comment</p>",
                  "creation_date": 1741515400,
                  "post_id": 999,
                  "owner": {
                    "display_name": "Bob"
                  }
                }
              ]
            }
            """);

        var result = checker.check(
                URI.create("https://stackoverflow.com/questions/12345678/example-question"),
                Instant.ofEpochSecond(1741510000));

        assertThat(result.lastUpdated()).isEqualTo(Instant.ofEpochSecond(1741515400));
        assertThat(result.updates()).hasSize(1);
        assertThat(result.updates().getFirst().eventType()).isEqualTo("Новый комментарий");
        assertThat(result.updates().getFirst().title()).isEqualTo("How to write Java streams?");
        assertThat(result.updates().getFirst().author()).isEqualTo("Bob");
        assertThat(result.updates().getFirst().preview()).isEqualTo("<p>This is a comment</p>");
    }

    @Test
    void check_filtersOutOldItems() {
        stubQuestionDetails();
        stubAnswers("""
            {
              "items": [
                {
                  "body": "<p>Old answer</p>",
                  "creation_date": 1741510000,
                  "last_activity_date": 1741510000,
                  "owner": {
                    "display_name": "Alice"
                  }
                }
              ]
            }
            """);
        stubComments("""
            {
              "items": []
            }
            """);

        var result = checker.check(
                URI.create("https://stackoverflow.com/questions/12345678/example-question"),
                Instant.ofEpochSecond(1741515330));

        assertThat(result.updates()).isEmpty();
        assertThat(result.lastUpdated()).isEqualTo(Instant.ofEpochSecond(1741515330));
    }

    @Test
    void check_throwsWhenStackoverflowApiIsUnavailable() {
        wireMock.stubFor(get(urlPathEqualTo("/questions/12345678"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .withQueryParam("filter", equalTo("default"))
                .withQueryParam("key", equalTo("test-key"))
                .withQueryParam("access_token", equalTo("test-token"))
                .willReturn(aResponse().withStatus(503)));

        assertThatThrownBy(() -> checker.check(
                        URI.create("https://stackoverflow.com/questions/12345678/example-question"),
                        Instant.ofEpochSecond(1741510000)))
                .isInstanceOf(org.springframework.web.client.HttpServerErrorException.ServiceUnavailable.class);
    }

    private void stubQuestionDetails() {
        wireMock.stubFor(get(urlPathEqualTo("/questions/12345678"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .withQueryParam("filter", equalTo("default"))
                .withQueryParam("key", equalTo("test-key"))
                .withQueryParam("access_token", equalTo("test-token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                              "items": [
                                {
                                  "title": "How to write Java streams?",
                                  "last_activity_date": 1741515200
                                }
                              ]
                            }
                            """)));
    }

    private void stubAnswers(String body) {
        wireMock.stubFor(get(urlPathEqualTo("/questions/12345678/answers"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .withQueryParam("filter", equalTo("withbody"))
                .withQueryParam("sort", equalTo("creation"))
                .withQueryParam("order", equalTo("desc"))
                .withQueryParam("key", equalTo("test-key"))
                .withQueryParam("access_token", equalTo("test-token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));
    }

    private void stubComments(String body) {
        wireMock.stubFor(get(urlPathEqualTo("/questions/12345678/comments"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .withQueryParam("filter", equalTo("withbody"))
                .withQueryParam("sort", equalTo("creation"))
                .withQueryParam("order", equalTo("desc"))
                .withQueryParam("key", equalTo("test-key"))
                .withQueryParam("access_token", equalTo("test-token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));
    }
}
