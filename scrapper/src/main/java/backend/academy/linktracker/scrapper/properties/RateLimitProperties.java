package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.Min;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.rate-limit")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class RateLimitProperties {

    private boolean enabled = true;

    @Min(1)
    private int limitForPeriod = 100;

    @DurationUnit(ChronoUnit.MILLIS)
    private Duration limitRefreshPeriod = Duration.ofMinutes(1);

    @DurationUnit(ChronoUnit.MILLIS)
    private Duration timeoutDuration = Duration.ZERO;
}
