package backend.academy.linktracker.scrapper.properties;

import backend.academy.linktracker.scrapper.properties.enums.BackoffStrategy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.resilience.http")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class HttpResilienceProperties {

    @Valid
    private Retry retry = new Retry();

    @Valid
    private CircuitBreaker circuitBreaker = new CircuitBreaker();

    @Getter
    @Setter
    public static class Retry {

        @Min(1)
        private int maxAttempts = 3;

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration waitDuration = Duration.ofMillis(200);

        @NotEmpty
        private Set<Integer> retriableStatuses = Set.of(500, 502, 503, 504);

        private BackoffStrategy backoffStrategy = BackoffStrategy.CONSTANT;

        @DecimalMin(value = "1.0", inclusive = false)
        private double exponentialMultiplier = 2.0;

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration maxWaitDuration = Duration.ofSeconds(5);
    }

    @Getter
    @Setter
    public static class CircuitBreaker {
        @Min(1)
        private int slidingWindowSize = 10;

        @Min(1)
        private int minimumNumberOfCalls = 5;

        @Min(1)
        @Max(100)
        private int failureRateThreshold = 100;

        @Min(1)
        private int permittedCallsInHalfOpenState = 5;

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration waitDurationInOpenState = Duration.ofSeconds(1);
    }
}
