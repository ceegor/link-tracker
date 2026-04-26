package backend.academy.linktracker.scrapper.domain.model;

import backend.academy.linktracker.scrapper.util.Lists;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record MonitoredLink(
        long id, URI url, List<Long> chatIds, @Nullable Instant lastUpdated) {
    public MonitoredLink {
        chatIds = Lists.copyOrEmpty(chatIds);
    }
}
