package backend.academy.linktracker.scrapper.api.dto;

import backend.academy.linktracker.scrapper.util.Lists;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.List;

public record AddLinkRequest(@NotNull URI link, List<String> tags, List<String> filters) {
    public AddLinkRequest {
        tags = Lists.copyOrEmpty(tags);
        filters = Lists.copyOrEmpty(filters);
    }
}
