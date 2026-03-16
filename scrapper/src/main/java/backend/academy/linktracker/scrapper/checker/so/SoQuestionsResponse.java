package backend.academy.linktracker.scrapper.checker.so;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SoQuestionsResponse(List<Item> items) {
    public SoQuestionsResponse {
        items = items == null ? List.of() : List.copyOf(items);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(@JsonProperty("last_activity_date") Long lastActivityDate) {}
}
