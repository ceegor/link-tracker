package backend.academy.linktracker.scrapper.checker;

import java.net.URI;
import java.time.Instant;

public interface LinkChecker {
    boolean supports(URI url);

    Instant fetchLastUpdated(URI url);
}
