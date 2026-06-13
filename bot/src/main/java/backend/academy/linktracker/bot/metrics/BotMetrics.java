package backend.academy.linktracker.bot.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Locale;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BotMetrics {

    private final MeterRegistry registry;

    public void incrementCommandRequest(String command) {
        Counter.builder("command_requests_total")
                .description("Processed Telegram bot commands")
                .tag("command", normalize(command))
                .register(registry)
                .increment();
    }

    public void incrementSentNotification() {
        Counter.builder("sent_notification_total")
                .description("Sent bot notifications")
                .register(registry)
                .increment();
    }

    public void incrementTelegramRequest(String requestType) {
        Counter.builder("telegram_requests")
                .description("Incoming Telegram text requests")
                .tag("request_type", normalize(requestType))
                .register(registry)
                .increment();
    }

    public <T> T recordCommandDuration(String scope, String scopeType, Supplier<T> action) {
        long startedAt = System.nanoTime();
        try {
            return action.get();
        } finally {
            recordCommandDuration(scope, scopeType, startedAt);
        }
    }

    public void recordCommandDuration(String scope, String scopeType, Runnable action) {
        long startedAt = System.nanoTime();
        try {
            action.run();
        } finally {
            recordCommandDuration(scope, scopeType, startedAt);
        }
    }

    private void recordCommandDuration(String scope, String scopeType, long startedAt) {
        double durationMs = (System.nanoTime() - startedAt) / 1_000_000.0;

        DistributionSummary.builder("command_duration_ms_total")
                .description("Bot operation duration in milliseconds")
                .tag("scope", normalize(scope))
                .tag("scope_type", normalize(scopeType))
                .serviceLevelObjectives(5, 10, 25, 50, 100, 250, 500, 1_000, 2_500, 5_000)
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
