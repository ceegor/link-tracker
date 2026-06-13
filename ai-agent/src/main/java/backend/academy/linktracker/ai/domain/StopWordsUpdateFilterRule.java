package backend.academy.linktracker.ai.domain;

import backend.academy.linktracker.ai.domain.filter.UpdateFilterRule;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.BotNotificationEvent;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@Order(20)
@RequiredArgsConstructor
public class StopWordsUpdateFilterRule implements UpdateFilterRule {
    private final AiAgentProperties properties;

    @Override
    public boolean shouldPass(BotNotificationEvent event) {
        String text = event.getText();
        if (!StringUtils.hasText(text)) {
            return true;
        }

        String normalizedText = normalize(text);
        return stopWords().stream().noneMatch(normalizedText::contains);
    }

    private Set<String> stopWords() {
        return properties.getFiltering().getStopWords().stream()
                .filter(StringUtils::hasText)
                .map(StopWordsUpdateFilterRule::normalize)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).strip();
    }
}
