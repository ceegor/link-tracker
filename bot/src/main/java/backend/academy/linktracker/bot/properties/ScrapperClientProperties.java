package backend.academy.linktracker.bot.properties;

import jakarta.validation.constraints.NotEmpty;
import java.time.Duration;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.URL;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.scrapper")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class ScrapperClientProperties {

    private Duration connectTimeout = Duration.ofSeconds(3);
    private Duration readTimeout = Duration.ofSeconds(5);

    @NotEmpty
    @URL
    private String baseUrl;

    private Transport transport = Transport.HTTP;
    private String grpcHost = "localhost";
    private int grpcPort = 9091;

    public enum Transport {
        HTTP,
        GRPC,
        KAFKA
    }
}
