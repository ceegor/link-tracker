package backend.academy.linktracker.scrapper.checker;

import java.net.URI;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public interface LinkChecker {
    boolean supports(URI url);

    LinkCheckResult check(URI url, @Nullable Instant lastSeenAt);
}
