package backend.academy.linktracker.scrapper.checker;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CompositeLinkChecker {

    private final List<LinkChecker> checkers;

    public CompositeLinkChecker(List<LinkChecker> checkers) {
        this.checkers = List.copyOf(checkers);
    }

    public Instant fetchLastUpdated(URI url) {
        return checkers.stream()
                .filter(c -> c.supports(url))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported url: " + url))
                .fetchLastUpdated(url);
    }
}
