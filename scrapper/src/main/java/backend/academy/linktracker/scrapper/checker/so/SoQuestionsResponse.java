package backend.academy.linktracker.scrapper.checker.so;

import backend.academy.linktracker.scrapper.util.Lists;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SoQuestionsResponse(List<Item> items) {
    public SoQuestionsResponse {
        items = Lists.copyOrEmpty(items);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(@JsonProperty("last_activity_date") Long lastActivityDate) {}
}
