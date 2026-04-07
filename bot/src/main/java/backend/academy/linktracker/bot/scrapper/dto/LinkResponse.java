package backend.academy.linktracker.bot.scrapper.dto;

import backend.academy.linktracker.bot.util.Lists;
import java.net.URI;
import java.util.List;

public record LinkResponse(Long id, URI url, List<String> tags, List<String> filters) {
    public LinkResponse {
        tags = Lists.copyOrEmpty(tags);
        filters = Lists.copyOrEmpty(filters);
    }
}
