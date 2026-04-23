package backend.academy.linktracker.scrapper.domain.model;

import backend.academy.linktracker.scrapper.util.Lists;
import java.net.URI;
import java.time.Instant;
import java.util.List;

public record MonitoredLink(long id, URI url, List<Long> chatIds, Instant lastUpdated) {
    public MonitoredLink {
        chatIds = Lists.copyOrEmpty(chatIds);
    }
}
