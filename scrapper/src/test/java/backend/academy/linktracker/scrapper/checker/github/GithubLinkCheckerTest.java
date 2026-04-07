package backend.academy.linktracker.scrapper.checker.github;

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
    void fetchLastUpdated_returnsPushedAt() {
        wireMock.stubFor(get(urlEqualTo("/repos/user/repo"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                {
                    "pushed_at": "2026-03-09T10:15:30Z",
                    "updated_at": "2026-03-09T09:00:00Z"
                }
                """)));

        Instant result = checker.fetchLastUpdated(URI.create("https://github.com/user/repo"));
        assertThat(result).isEqualTo(Instant.parse("2026-03-09T10:15:30Z"));
    }

    @Test
    void fetchLastUpdated_fallsBackToUpdatedAt() {
        wireMock.stubFor(get(urlEqualTo("/repos/user/repo"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                      {
                        "pushed_at": null,
                        "updated_at": "2026-03-09T09:00:00Z"
                      }
                      """)));

        Instant result = checker.fetchLastUpdated(URI.create("https://github.com/user/repo"));
        assertThat(result).isEqualTo(Instant.parse("2026-03-09T09:00:00Z"));
    }
}
