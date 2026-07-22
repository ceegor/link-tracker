package backend.academy.linktracker.scrapper.metrics;

import backend.academy.linktracker.scrapper.domain.repository.LinkRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import java.util.Locale;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ScrapperMetrics {

    private final MeterRegistry registry;
    private final LinkRepository linkRepository;

    @PostConstruct
    public void registerGauges() {
        registerLinksOnTrackGauge("github.com");
        registerLinksOnTrackGauge("stackoverflow.com");
    }

    public void incrementApiRequests(String source) {
        Counter.builder("api_requests")
                .description("Incoming Scrapper API requests")
                .tag("source", normalize(source))
                .register(registry)
                .increment();
    }

    public <T> T recordRequestDuration(String scope, String scopeType, Supplier<T> action) {
        long startedAt = System.nanoTime();
        try {
            return action.get();
        } finally {
            recordRequestDuration(scope, scopeType, startedAt);
        }
    }

    public void recordRequestDuration(String scope, String scopeType, Runnable action) {
        long startedAt = System.nanoTime();
        try {
            action.run();
        } finally {
            recordRequestDuration(scope, scopeType, startedAt);
        }
    }

    private void registerLinksOnTrackGauge(String trackedSource) {
        Gauge.builder(
                        "links_on_track_total",
                        linkRepository,
                        repository -> repository.countMonitoredLinksByHost(trackedSource))
                .description("Active monitored links grouped by tracked source")
                .tag("tracked_source", trackedSource)
                .register(registry);
    }

    private void recordRequestDuration(String scope, String scopeType, long startedAt) {
        double durationMs = (System.nanoTime() - startedAt) / 1_000_000.0;

        DistributionSummary.builder("request_duration_ms_total")
                .description("Scrapper operation duration in milliseconds")
                .tag("scope", normalize(scope))
                .tag("scope_type", normalize(scopeType))
                .serviceLevelObjectives(5, 10, 25, 50, 100, 250, 500, 1_000, 2_500, 5_000, 10_000)
                .register(registry)
                .record(durationMs);
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]+", "_");
    }
}
