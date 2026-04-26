package backend.academy.linktracker.scrapper.checker;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record DetectedLinkUpdate(
        String eventType,
        @Nullable String title,
        String author,
        Instant createdAt,
        @Nullable String preview) {}
