package backend.academy.linktracker.bot.scrapper.dto;

import java.util.List;

public record ListLinksResponse(List<LinkResponse> links, Integer size) {
    public ListLinksResponse {
        links = links == null ? List.of() : List.copyOf(links);
    }
}
