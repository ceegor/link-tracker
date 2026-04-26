package backend.academy.linktracker.scrapper.checker.so;

import backend.academy.linktracker.scrapper.util.Lists;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SoAnswersResponse(List<Item> items) {
    public SoAnswersResponse {
        items = Lists.copyOrEmpty(items);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            @Nullable String body,
            @Nullable Owner owner,
            @Nullable @JsonProperty("creation_date") Long creationDate,
            @Nullable @JsonProperty("last_activity_date") Long lastActivityDate) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Owner(
            @Nullable @JsonProperty("display_name") String displayName) {}
}
