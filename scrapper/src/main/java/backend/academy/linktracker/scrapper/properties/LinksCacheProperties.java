package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@EqualsAndHashCode
@NoArgsConstructor
@ConfigurationProperties(prefix = "app.cache.links")
public class LinksCacheProperties {

    @NotNull
    private Duration ttl = Duration.ofMinutes(5);

    private boolean enabled = true;

    private ClientSide clientSide = new ClientSide();

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ClientSide {
        private boolean enabled = true;
        private int maxEntries = 10_000;
    }
}
