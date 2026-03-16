package backend.academy.linktracker.scrapper.api.dto;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.List;

public record AddLinkRequest(@NotNull URI link, List<String> tags, List<String> filters) {
    public AddLinkRequest {
        tags = tags == null ? List.of() : List.copyOf(tags);
        filters = filters == null ? List.of() : List.copyOf(filters);
    }
}
