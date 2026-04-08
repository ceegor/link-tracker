package backend.academy.linktracker.scrapper.checker.so;

import backend.academy.linktracker.scrapper.util.Lists;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SoQuestionDetailsResponse(List<Item> items) {
    public SoQuestionDetailsResponse {
        items = Lists.copyOrEmpty(items);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            @Nullable String title,
            @Nullable @JsonProperty("last_activity_date") Long lastActivityDate) {}
}
