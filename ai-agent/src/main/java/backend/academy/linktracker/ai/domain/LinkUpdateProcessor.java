package backend.academy.linktracker.ai.domain;

import backend.academy.linktracker.ai.domain.filter.UpdateFilter;
import backend.academy.linktracker.ai.domain.priority.UpdatePrioritizer;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.summarization.Summarizer;
import com.example.notification.BotNotificationEvent;
import com.example.notification.NotificationEventType;
import com.example.notification.NotificationPriority;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class LinkUpdateProcessor {

    private final UpdateFilter filter;
    private final Summarizer summarizer;
    private final int summarizationThreshold;
    private final UpdatePrioritizer prioritizer;

    public LinkUpdateProcessor(
            UpdateFilter filter, Summarizer summarizer, AiAgentProperties properties, UpdatePrioritizer prioritizer) {
        this.filter = filter;
        this.summarizer = summarizer;
        this.summarizationThreshold = properties.getSummarization().getThreshold();
        this.prioritizer = prioritizer;
    }

    public Optional<BotNotificationEvent> process(BotNotificationEvent event) {
        if (event == null) {
            return Optional.empty();
        }

        if (event.getType() != NotificationEventType.LINK_UPDATE) {
            return Optional.of(event);
        }

        if (!filter.shouldPass(event)) {
            return Optional.empty();
        }

        String text = event.getText();
        NotificationPriority priority = prioritizer.prioritize(text);
        String processedText = text.length() > summarizationThreshold ? summarizer.summarize(text) : text;

        return Optional.of(BotNotificationEvent.newBuilder(event)
                .setText(processedText)
                .setPriority(priority)
                .build());
    }
}
