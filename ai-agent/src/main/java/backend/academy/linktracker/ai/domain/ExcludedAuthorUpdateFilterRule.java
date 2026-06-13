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
@Order(10)
@RequiredArgsConstructor
public class ExcludedAuthorUpdateFilterRule implements UpdateFilterRule {
    private final AiAgentProperties properties;

    @Override
    public boolean shouldPass(BotNotificationEvent event) {
        String author = event.getAuthor();
        if (!StringUtils.hasText(author)) {
            return true;
        }

        return !excludedAuthors().contains(normalize(author));
    }

    private Set<String> excludedAuthors() {
        return properties.getFiltering().getExcludedAuthors().stream()
                .filter(StringUtils::hasText)
                .map(ExcludedAuthorUpdateFilterRule::normalize)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).strip();
    }
}
