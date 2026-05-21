package backend.academy.linktracker.bot.properties;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.notifications.kafka")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class KafkaNotificationProperties {

    @NotBlank
    private String topic = "link.processed-updates";

    @NotBlank
    private String dlqTopic = "link-updates-dlq";

    private boolean consumerEnabled = true;

    @Min(0)
    private int retryAttempts = 3;

    @DurationUnit(ChronoUnit.MILLIS)
    private Duration retryBackoff = Duration.ofSeconds(1);
}
