package backend.academy.linktracker.scrapper.api.dto;

import backend.academy.linktracker.scrapper.util.Lists;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record ReplaceLinkTagsRequest(List<@Positive Long> tagIds) {
    public ReplaceLinkTagsRequest {
        tagIds = Lists.copyOrEmpty(tagIds);
    }
}
