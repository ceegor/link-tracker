package backend.academy.linktracker.scrapper.domain.model;

import java.net.URI;
import java.time.Instant;
import java.util.List;

public record MonitoredLink(long id, URI url, List<Long> chatIds, Instant lastUpdated) {
    public MonitoredLink {
        chatIds = chatIds == null ? List.of() : List.copyOf(chatIds);
    }
}
