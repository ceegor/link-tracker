package backend.academy.linktracker.scrapper.api.dto;

import backend.academy.linktracker.scrapper.util.Lists;
import java.util.List;

public record ListLinksResponse(List<LinkResponse> links, Integer size) {
    public ListLinksResponse {
        links = Lists.copyOrEmpty(links);
    }
}
