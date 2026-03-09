package backend.academy.linktracker.scrapper.checker;

import org.springframework.stereotype.Component;
import java.net.URI;
import java.time.Instant;
import java.util.List;

@Component
public class CompositeLinkChecker {

    private final List<LinkChecker> checkers;

    public CompositeLinkChecker(List<LinkChecker> checkers) {
        this.checkers = checkers;
    }

    public Instant fetchLastUpdated(URI url) {
        return checkers.stream()
            .filter(c -> c.supports(url))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unsupported url: " + url))
            .fetchLastUpdated(url);
    }
}
