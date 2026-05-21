package backend.academy.linktracker.ai.domain;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.BotNotificationEvent;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class UpdateFilter {

    private final Set<String> stopWords;
    private final Set<String> excludedAuthors;
    private final int minLength;

    public UpdateFilter(AiAgentProperties properties) {
        AiAgentProperties.Filtering filtering = properties.getFiltering();

        this.stopWords = normalize(filtering.getStopWords());
        this.excludedAuthors = normalize(filtering.getExcludedAuthors());
        this.minLength = filtering.getMinLength();
    }

    public boolean shouldPass(BotNotificationEvent event) {
        String text = event.getText();
        if (!StringUtils.hasText(text) || text.strip().length() < minLength) {
            return false;
        }

        String author = event.getAuthor();
        if (StringUtils.hasText(author) && excludedAuthors.contains(normalize(author))) {
            return false;
        }

        String normalizedText = normalize(text);
        return stopWords.stream().noneMatch(normalizedText::contains);
    }

    private static Set<String> normalize(Iterable<String> values) {
        return java.util.stream.StreamSupport.stream(values.spliterator(), false)
                .filter(StringUtils::hasText)
                .map(UpdateFilter::normalize)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).strip();
    }
}
