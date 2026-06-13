package backend.academy.linktracker.scrapper.checker;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class CompositeLinkChecker {

    private final List<LinkChecker> checkers;
    private final ScrapperMetrics metrics;

    public CompositeLinkChecker(List<LinkChecker> checkers, ScrapperMetrics metrics) {
        this.checkers = List.copyOf(checkers);
        this.metrics = metrics;
    }

    public LinkCheckResult check(URI url, @Nullable Instant lastSeenAt) {
        LinkChecker checker = checkers.stream()
            .filter(c -> c.supports(url))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unsupported url:" + url));

        return metrics.recordRequestDuration(
            "external_source",
            trackedSource(url),
            () -> checker.check(url, lastSeenAt));
    }

    private static String trackedSource(URI url) {
        String host = url.getHost();
        if (host == null || host.isBlank()) {
            return "unknown";
        }

        String normalized = host.toLowerCase(Locale.ROOT);
        if (normalized.contains("github.com")) {
            return "github.com";
        }
        if (normalized.contains("stackoverflow.com")) {
            return "stackoverflow.com";
        }

        return normalized;
    }
}
