package backend.academy.linktracker.scrapper.domain.model;

import backend.academy.linktracker.scrapper.util.Lists;
import java.net.URI;
import java.util.List;

public record TrackedLink(long id, URI url, List<String> tags, List<String> filters) {
    public TrackedLink {
        tags = Lists.copyOrEmpty(tags);
        filters = Lists.copyOrEmpty(filters);
    }
}
