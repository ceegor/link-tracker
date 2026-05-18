package backend.academy.linktracker.scrapper.properties;

import backend.academy.linktracker.scrapper.properties.enums.AccessType;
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
@ConfigurationProperties(prefix = "app")
public class PersistenceProperties {
    private AccessType accessType = AccessType.SQL;
}
