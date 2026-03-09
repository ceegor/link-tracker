package backend.academy.linktracker.scrapper.properties;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.validation.annotation.Validated;
import java.time.Duration;
import java.time.temporal.ChronoUnit;

@Getter
@Validated
@Setter
@EqualsAndHashCode
@NoArgsConstructor
@ConfigurationProperties(prefix = "app.scheduler")
public class SchedulerProperties {
    private boolean enabled = true;

    @DurationUnit(ChronoUnit.MILLIS)
    private Duration interval = Duration.ofSeconds(10);
}
