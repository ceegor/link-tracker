package backend.academy.linktracker.scrapper.configuration.resilience;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.configuration.resilience.backoff.ConstantRetryBackoffStrategy;
import backend.academy.linktracker.scrapper.configuration.resilience.backoff.ExponentialRetryBackoffStrategy;
import backend.academy.linktracker.scrapper.configuration.resilience.backoff.RetryBackoffStrategy;
import backend.academy.linktracker.scrapper.properties.HttpResilienceProperties;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientResponseException;

public class Resilience4jExternalHttpExecutorTest {

    @Test
    void execute_usesConfiguredConstantBackoffBetweenRetryAttempts() {
        HttpResilienceProperties properties = new HttpResilienceProperties();
        properties.getRetry().setMaxAttempts(3);
        properties.getRetry().setWaitDuration(Duration.ofMillis(100));
        properties.getRetry().setRetriableStatuses(Set.of(500));
        properties.getCircuitBreaker().setMinimumNumberOfCalls(10);
        properties.getCircuitBreaker().setSlidingWindowSize(10);

        Resilience4jExternalHttpExecutor executor =
                new Resilience4jExternalHttpExecutor(properties, backoffStrategies());
        AtomicInteger calls = new AtomicInteger();
        List<Long> attemptTimes = new ArrayList<>();

        String result = executor.execute("constant-backoff-test", () -> {
            attemptTimes.add(System.nanoTime());
            if (calls.incrementAndGet() < 3) {
                throw serverError();
            }
            return "ok";
        });

        assertThat(result).isEqualTo("ok");
        assertThat(calls).hasValue(3);

        Duration firstGap = Duration.ofNanos(attemptTimes.get(1) - attemptTimes.get(0));
        Duration secondGap = Duration.ofNanos(attemptTimes.get(2) - attemptTimes.get(1));

        assertThat(firstGap).isGreaterThanOrEqualTo(Duration.ofMillis(90));
        assertThat(secondGap).isGreaterThanOrEqualTo(Duration.ofMillis(90));
    }

    @Test
    void exponentialBackoffStrategy_increasesRetryInterval() {
        HttpResilienceProperties.Retry properties = new HttpResilienceProperties.Retry();
        properties.setWaitDuration(Duration.ofMillis(80));
        properties.setExponentialMultiplier(2.0);
        properties.setMaxWaitDuration(Duration.ofSeconds(1));

        var intervalFunction = new ExponentialRetryBackoffStrategy().intervalFunction(properties);

        assertThat(intervalFunction.apply(1)).isEqualTo(80L);
        assertThat(intervalFunction.apply(2)).isEqualTo(160L);
        assertThat(intervalFunction.apply(3)).isEqualTo(320L);
    }

    private static RestClientResponseException serverError() {
        return new RestClientResponseException(
                "Server error",
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                HttpHeaders.EMPTY,
                new byte[0],
                StandardCharsets.UTF_8);
    }

    private static List<RetryBackoffStrategy> backoffStrategies() {
        return List.of(new ConstantRetryBackoffStrategy(), new ExponentialRetryBackoffStrategy());
    }
}
