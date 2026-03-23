package backend.academy.linktracker.scrapper.api.dto;

import backend.academy.linktracker.scrapper.util.Lists;
import java.net.URI;
import java.util.List;

public record LinkResponse(Long id, URI url, List<String> tags, List<String> filters) {
    public LinkResponse {
        tags = Lists.copyOrEmpty(tags);
        filters = Lists.copyOrEmpty(filters);
    }
}
