package backend.academy.linktracker.scrapper.checker.github;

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

public class GithubLinkCheckerTest {

    @RegisterExtension
    static WireMockExtension wireMock =
            WireMockExtension.newInstance().options(options().dynamicPort()).build();

    private GithubLinkChecker checker;

    @BeforeEach
    void setUp() {
        RestClient restClient = RestClient.builder()
                .baseUrl(wireMock.getRuntimeInfo().getHttpBaseUrl())
                .build();
        checker = new GithubLinkChecker(restClient);
    }

    @Test
    void supportsGithubRepositoryUrl() {
        assertThat(checker.supports(URI.create("https://github.com/user/repo"))).isTrue();
    }

    @Test
    void doesNotSupportGithubRepositoryUrl() {
        assertThat(checker.supports(URI.create("https://example.com/user/repo")))
                .isFalse();
    }

    @Test
    void check_returnsNewIssue() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .withQueryParam("state", equalTo("all"))
                .withQueryParam("sort", equalTo("created"))
                .withQueryParam("direction", equalTo("desc"))
                .withQueryParam("per_page", equalTo("100"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                        [
                          {
                            "title": "Bug report",
                            "body": "Issue body",
                            "created_at": "2026-03-09T10:15:30Z",
                            "user": { "login": "alice" }
                          }
                        ]
                        """)));

        var result = checker.check(URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z"));

        assertThat(result.lastUpdated()).isEqualTo(Instant.parse("2026-03-09T10:15:30Z"));
        assertThat(result.updates()).hasSize(1);
        assertThat(result.updates().getFirst().eventType()).isEqualTo("Новый Issue");
        assertThat(result.updates().getFirst().title()).isEqualTo("Bug report");
        assertThat(result.updates().getFirst().author()).isEqualTo("alice");
        assertThat(result.updates().getFirst().preview()).isEqualTo("Issue body");
    }

    @Test
    void check_returnsNewPullRequest() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                        [
                          {
                            "title": "Add feature",
                            "body": "PR body",
                            "created_at": "2026-03-09T12:00:00Z",
                            "user": { "login": "bob" },
                            "pull_request": { "url": "https://api.github.com/repos/user/repo/pulls/1" }
                          }
                        ]
                        """)));

        var result = checker.check(URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T11:00:00Z"));

        assertThat(result.updates()).hasSize(1);
        assertThat(result.updates().getFirst().eventType()).isEqualTo("Новый PR");
    }

    @Test
    void check_filtersOutOldItems() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                        [
                          {
                            "title": "Old issue",
                            "body": "Old body",
                            "created_at": "2026-03-09T08:00:00Z",
                            "user": { "login": "alice" }
                          }
                        ]
                        """)));

        var result = checker.check(URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z"));

        assertThat(result.updates()).isEmpty();
        assertThat(result.lastUpdated()).isEqualTo(Instant.parse("2026-03-09T09:00:00Z"));
    }

    @Test
    void check_throwsWhenGithubApiIsUnavailable() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .withQueryParam("state", equalTo("all"))
                .withQueryParam("sort", equalTo("created"))
                .withQueryParam("direction", equalTo("desc"))
                .withQueryParam("per_page", equalTo("100"))
                .willReturn(aResponse().withStatus(503)));

        assertThatThrownBy(() -> checker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(org.springframework.web.client.HttpServerErrorException.ServiceUnavailable.class);
    }
}
