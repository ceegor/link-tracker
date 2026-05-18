package backend.academy.linktracker.scrapper.checker.github;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.scrapper.configuration.resilience.Resilience4jExternalHttpExecutor;
import backend.academy.linktracker.scrapper.configuration.resilience.backoff.ConstantRetryBackoffStrategy;
import backend.academy.linktracker.scrapper.configuration.resilience.backoff.ExponentialRetryBackoffStrategy;
import backend.academy.linktracker.scrapper.configuration.resilience.backoff.RetryBackoffStrategy;
import backend.academy.linktracker.scrapper.properties.HttpResilienceProperties;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

public class GithubLinkCheckerTest {

    @RegisterExtension
    static WireMockExtension wireMock =
            WireMockExtension.newInstance().options(options().dynamicPort()).build();

    private GithubLinkChecker checker;

    @BeforeEach
    void setUp() {
        wireMock.resetAll();
        checker = new GithubLinkChecker(testRestClient());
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

    @Test
    void check_retriesRetriableStatusAndReturnsSuccess() {
        String scenario = "github retry";

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("second"));

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("second")
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("success"));

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("success")
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]")));

        GithubLinkChecker resilientChecker = resilientChecker(3, Set.of(500));

        var result = resilientChecker.check(
                URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z"));

        assertThat(result.updates()).isEmpty();
        wireMock.verify(3, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));
    }

    @Test
    void check_doesNotRetryNonRetriableStatus() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .willReturn(aResponse().withStatus(400)));

        GithubLinkChecker resilientChecker = resilientChecker(3, Set.of(500));

        assertThatThrownBy(() -> resilientChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);

        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));
    }

    @Test
    void check_circuitBreakerOpensAndRejectsCallsWithoutHttpRequest() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .willReturn(aResponse().withStatus(503)));

        GithubLinkChecker resilientChecker = resilientChecker(1, Set.of(502), 2, 2, 50, 1, Duration.ofSeconds(5));

        assertThatThrownBy(() -> resilientChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(org.springframework.web.client.HttpServerErrorException.ServiceUnavailable.class);

        assertThatThrownBy(() -> resilientChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(org.springframework.web.client.HttpServerErrorException.ServiceUnavailable.class);

        assertThatThrownBy(() -> resilientChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(CallNotPermittedException.class);

        wireMock.verify(2, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));
    }

    @Test
    void check_circuitBreakerClosesAfterSuccessfulHalfOpenProbes() {
        String scenario = "github half-open closed";

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("second failure"));

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("second failure")
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("first probe"));

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("first probe")
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]"))
                .willSetStateTo("second probe"));

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("second probe")
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]"))
                .willSetStateTo("closed"));

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("closed")
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]")));

        GithubLinkChecker resilientChecker = resilientChecker(1, Set.of(502), 2, 2, 50, 2, Duration.ofMillis(50));

        assertThatThrownBy(() -> resilientChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(org.springframework.web.client.HttpServerErrorException.ServiceUnavailable.class);

        assertThatThrownBy(() -> resilientChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(org.springframework.web.client.HttpServerErrorException.ServiceUnavailable.class);

        await().atMost(Duration.ofSeconds(1))
                .pollInterval(Duration.ofMillis(20))
                .ignoreException(CallNotPermittedException.class)
                .untilAsserted(() -> {
                    var result = resilientChecker.check(
                            URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z"));
                    assertThat(result.updates()).isEmpty();
                });

        assertThat(resilientChecker
                        .check(URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z"))
                        .updates())
                .isEmpty();

        assertThat(resilientChecker
                        .check(URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z"))
                        .updates())
                .isEmpty();

        wireMock.verify(5, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));
    }

    @Test
    void check_timesOutWhenExternalServiceRespondsTooSlowly() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .willReturn(aResponse()
                        .withFixedDelay(1000)
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]")));

        GithubLinkChecker timeoutChecker = new GithubLinkChecker(testRestClient(Duration.ofMillis(100)));

        long startedAt = System.nanoTime();

        assertThatThrownBy(() -> timeoutChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(ResourceAccessException.class);

        Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);
        assertThat(elapsed).isLessThan(Duration.ofMillis(900));
    }

    @Test
    void check_circuitBreakerReturnsToOpenWhenHalfOpenProbeFails() {
        String scenario = "github half-open open";

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("second failure"));

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("second failure")
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("probe failure"));

        wireMock.stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("probe failure")
                .willReturn(aResponse().withStatus(503)));

        GithubLinkChecker resilientChecker = resilientChecker(1, Set.of(502), 2, 2, 50, 1, Duration.ofMillis(50));

        assertThatThrownBy(() -> resilientChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(org.springframework.web.client.HttpServerErrorException.ServiceUnavailable.class);

        assertThatThrownBy(() -> resilientChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(org.springframework.web.client.HttpServerErrorException.ServiceUnavailable.class);

        await().atMost(Duration.ofSeconds(1))
                .pollInterval(Duration.ofMillis(20))
                .ignoreException(CallNotPermittedException.class)
                .until(() -> {
                    try {
                        resilientChecker.check(
                                URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z"));
                        return false;
                    } catch (org.springframework.web.client.HttpServerErrorException.ServiceUnavailable ex) {
                        return true;
                    }
                });

        assertThatThrownBy(() -> resilientChecker.check(
                        URI.create("https://github.com/user/repo"), Instant.parse("2026-03-09T09:00:00Z")))
                .isInstanceOf(CallNotPermittedException.class);

        wireMock.verify(3, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));
    }

    private GithubLinkChecker resilientChecker(int maxAttempts, Set<Integer> retriableStatuses) {
        return resilientChecker(maxAttempts, retriableStatuses, 10, 10, 100, 1, Duration.ofSeconds(1));
    }

    private GithubLinkChecker resilientChecker(
            int maxAttempts,
            Set<Integer> retriableStatuses,
            int minimumNumberOfCalls,
            int slidingWindowSize,
            int failureRateThreshold,
            int permittedCallsInHalfOpenState,
            Duration waitDurationInOpenState) {
        RestClient restClient = testRestClient();

        HttpResilienceProperties properties = new HttpResilienceProperties();
        properties.getRetry().setMaxAttempts(maxAttempts);
        properties.getRetry().setWaitDuration(Duration.ofMillis(10));
        properties.getRetry().setRetriableStatuses(retriableStatuses);
        properties.getCircuitBreaker().setMinimumNumberOfCalls(minimumNumberOfCalls);
        properties.getCircuitBreaker().setSlidingWindowSize(slidingWindowSize);
        properties.getCircuitBreaker().setFailureRateThreshold(failureRateThreshold);
        properties.getCircuitBreaker().setPermittedCallsInHalfOpenState(permittedCallsInHalfOpenState);
        properties.getCircuitBreaker().setWaitDurationInOpenState(waitDurationInOpenState);

        return new GithubLinkChecker(restClient, new Resilience4jExternalHttpExecutor(properties, backoffStrategies()));
    }

    private RestClient testRestClient() {
        return testRestClient(Duration.ofSeconds(5));
    }

    private RestClient testRestClient(Duration readTimeout) {
        HttpClient httpClient =
                HttpClient.newBuilder().connectTimeout(Duration.ofMillis(100)).build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);

        return RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(wireMock.getRuntimeInfo().getHttpBaseUrl())
                .build();
    }

    private static List<RetryBackoffStrategy> backoffStrategies() {
        return List.of(new ConstantRetryBackoffStrategy(), new ExponentialRetryBackoffStrategy());
    }
}
