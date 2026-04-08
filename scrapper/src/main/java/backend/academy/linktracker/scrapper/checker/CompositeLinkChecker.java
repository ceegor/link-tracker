package backend.academy.linktracker.scrapper.checker;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class CompositeLinkChecker {

    private final List<LinkChecker> checkers;

    public CompositeLinkChecker(List<LinkChecker> checkers) {
        this.checkers = List.copyOf(checkers);
    }

    public LinkCheckResult check(URI url, @Nullable Instant lastSeenAt) {
        return checkers.stream()
                .filter(c -> c.supports(url))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported url:" + url))
                .check(url, lastSeenAt);
    }
}
