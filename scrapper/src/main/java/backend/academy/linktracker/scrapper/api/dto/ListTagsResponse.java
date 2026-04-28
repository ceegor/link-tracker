package backend.academy.linktracker.scrapper.api.dto;

import backend.academy.linktracker.scrapper.util.Lists;
import java.util.List;

public record ListTagsResponse(List<TagResponse> tags, int size) {
    public ListTagsResponse {
        tags = Lists.copyOrEmpty(tags);
    }
}
