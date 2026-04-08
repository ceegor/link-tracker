package backend.academy.linktracker.scrapper.checker;

import backend.academy.linktracker.scrapper.util.Lists;
import java.time.Instant;
import java.util.List;

public record LinkCheckResult(Instant lastUpdated, List<DetectedLinkUpdate> updates) {
    public LinkCheckResult {
        updates = Lists.copyOrEmpty(updates);
    }
}
