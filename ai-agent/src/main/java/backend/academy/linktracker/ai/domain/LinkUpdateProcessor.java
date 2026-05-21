package backend.academy.linktracker.ai.domain;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.summarization.Summarizer;
import com.example.notification.BotNotificationEvent;
import com.example.notification.NotificationEventType;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class LinkUpdateProcessor {

    private final UpdateFilter filter;
    private final Summarizer summarizer;
    private final int summarizationThreshold;

    public LinkUpdateProcessor(UpdateFilter filter, Summarizer summarizer, AiAgentProperties properties) {
        this.filter = filter;
        this.summarizer = summarizer;
        this.summarizationThreshold = properties.getSummarization().getThreshold();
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
        String processedText = text.length() > summarizationThreshold ? summarizer.summarize(text) : text;

        return Optional.of(
                BotNotificationEvent.newBuilder(event).setText(processedText).build());
    }
}
