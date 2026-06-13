package backend.academy.linktracker.ai.domain.priority;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.NotificationPriority;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UpdatePrioritizer {
    private final AiAgentProperties properties;

    public NotificationPriority prioritize(String text) {
        String normalized = normalize(text);

        if (containsAny(normalized, properties.getPrioritization().getHighKeywords())) {
            return NotificationPriority.HIGH;
        }

        if (containsAny(normalized, properties.getPrioritization().getLowKeywords())) {
            return NotificationPriority.LOW;
        }

        return NotificationPriority.MEDIUM;
    }

    private static boolean containsAny(String text, Iterable<String> keywords) {
        for (String keyword : keywords) {
            if (keyword != null && !keyword.isBlank() && text.contains(normalize(keyword))) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).strip();
    }
}
