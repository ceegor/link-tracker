package backend.academy.linktracker.bot.scrapper.dto;

import backend.academy.linktracker.bot.util.Lists;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.List;

public record AddLinkRequest(@NotNull URI link, List<String> tags, List<String> filters) {
    public AddLinkRequest {
        tags = Lists.copyOrEmpty(tags);
        filters = Lists.copyOrEmpty(filters);
    }
}
