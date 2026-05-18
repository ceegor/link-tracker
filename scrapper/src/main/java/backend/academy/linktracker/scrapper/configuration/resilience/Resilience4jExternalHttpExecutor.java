package backend.academy.linktracker.scrapper.configuration.resilience;

import backend.academy.linktracker.scrapper.configuration.resilience.backoff.RetryBackoffStrategy;
import backend.academy.linktracker.scrapper.properties.HttpResilienceProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class Resilience4jExternalHttpExecutor implements ExternalHttpExecutor {

    private final HttpResilienceProperties properties;
    private final ConcurrentMap<String, Retry> retries = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, CircuitBreaker> circuitBreakers = new ConcurrentHashMap<>();
    private final List<RetryBackoffStrategy> backoffStrategies;

    public Resilience4jExternalHttpExecutor(
            HttpResilienceProperties properties, List<RetryBackoffStrategy> backoffStrategies) {
        this.properties = properties;
        this.backoffStrategies = backoffStrategies;
    }

    @Override
    public <T> T execute(String name, Supplier<T> supplier) {
        Supplier<T> protectedCall = CircuitBreaker.decorateSupplier(circuitBreaker(name), supplier);

        if (properties.getRetry().getMaxAttempts() <= 1) {
            return protectedCall.get();
        }

        Supplier<T> retried = Retry.decorateSupplier(retry(name), protectedCall);
        return retried.get();
    }

    private Retry retry(String name) {
        return retries.computeIfAbsent(
                name,
                ignored -> Retry.of(
                        name,
                        RetryConfig.custom()
                                .maxAttempts(properties.getRetry().getMaxAttempts())
                                .intervalFunction(intervalFunction())
                                .retryOnException(this::isRetryable)
                                .build()));
    }

    private IntervalFunction intervalFunction() {
        var retry = properties.getRetry();

        return backoffStrategies.stream()
                .filter(strategy -> strategy.supports(retry.getBackoffStrategy()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unsupported retry backoff strategy: " + retry.getBackoffStrategy()))
                .intervalFunction(retry);
    }

    private CircuitBreaker circuitBreaker(String name) {
        var config = properties.getCircuitBreaker();

        return circuitBreakers.computeIfAbsent(
                name,
                ignored -> CircuitBreaker.of(
                        name,
                        CircuitBreakerConfig.custom()
                                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                                .slidingWindowSize(config.getSlidingWindowSize())
                                .minimumNumberOfCalls(config.getMinimumNumberOfCalls())
                                .failureRateThreshold(config.getFailureRateThreshold())
                                .permittedNumberOfCallsInHalfOpenState(config.getPermittedCallsInHalfOpenState())
                                .waitDurationInOpenState(config.getWaitDurationInOpenState())
                                .recordException(this::isCircuitBreakerFailure)
                                .build()));
    }

    private boolean isRetryable(Throwable ex) {
        if (ex instanceof RestClientResponseException http) {
            return properties
                    .getRetry()
                    .getRetriableStatuses()
                    .contains(http.getStatusCode().value());
        }
        return ex instanceof RestClientException;
    }

    private boolean isCircuitBreakerFailure(Throwable ex) {
        if (ex instanceof RestClientResponseException http) {
            return http.getStatusCode().is5xxServerError();
        }
        return ex instanceof RestClientException;
    }
}
