package backend.academy.linktracker.scrapper.domain.model;

import java.net.URI;
import java.util.List;

public record TrackedLink(long id, URI url, List<String> tags, List<String> filters) {
    public TrackedLink {
        tags = tags == null ? List.of() : List.copyOf(tags);
        filters = filters == null ? List.of() : List.copyOf(filters);
    }
}
