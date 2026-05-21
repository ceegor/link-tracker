package backend.academy.linktracker.scrapper.properties;

import backend.academy.linktracker.scrapper.properties.enums.Transport;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.Duration;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.URL;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.bot")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class BotClientProperties {

    private Duration connectTimeout = Duration.ofSeconds(3);
    private Duration readTimeout = Duration.ofSeconds(5);

    @NotEmpty
    @URL
    private String baseUrl;

    private Transport transport = Transport.KAFKA;
    private String grpcHost = "localhost";
    private int grpcPort = 9090;

    @NotBlank
    private String kafkaTopic = "link.raw-updates";

    private boolean fallbackHttpEnabled = true;
}
