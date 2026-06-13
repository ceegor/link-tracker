package backend.academy.linktracker.ai.domain;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.domain.filter.ExcludedAuthorUpdateFilterRule;
import backend.academy.linktracker.ai.domain.filter.MinLengthUpdateFilterRule;
import backend.academy.linktracker.ai.domain.filter.StopWordsUpdateFilterRule;
import backend.academy.linktracker.ai.domain.filter.UpdateFilter;
import backend.academy.linktracker.ai.domain.priority.UpdatePrioritizer;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.BotNotificationEvent;
import com.example.notification.NotificationEventType;
import com.example.notification.NotificationPriority;
import java.util.List;
import org.junit.jupiter.api.Test;

public class LinkUpdateProcessorTest {
    @Test
    void process_whenTextContainsStopWord_filtersUpdate() {
        LinkUpdateProcessor processor = processor(properties());

        assertThat(processor.process(event("Useful text with spam inside", "alice")))
                .isEmpty();
    }

    @Test
    void process_whenAuthorIsExcluded_filtersUpdate() {
        LinkUpdateProcessor processor = processor(properties());

        assertThat(processor.process(event("Valid update text", "bot-user"))).isEmpty();
    }

    @Test
    void process_whenTextIsShorterThanMinimumLength_filtersUpdate() {
        LinkUpdateProcessor processor = processor(properties());

        assertThat(processor.process(event("too short", "alice"))).isEmpty();
    }

    @Test
    void process_whenUpdateIsValidAndShort_passesWithoutSummarization() {
        RecordingSummarizer summarizer = new RecordingSummarizer();
        LinkUpdateProcessor processor = processor(properties(), summarizer);

        assertThat(processor.process(event("Valid update text", "alice")))
                .hasValueSatisfying(processed -> assertThat(processed.getText()).isEqualTo("Valid update text"));

        assertThat(summarizer.calls()).isZero();
    }

    @Test
    void process_whenUpdateIsLong_summarizesText() {
        RecordingSummarizer summarizer = new RecordingSummarizer();
        AiAgentProperties properties = properties();
        properties.getSummarization().setThreshold(10);

        LinkUpdateProcessor processor = processor(properties, summarizer);

        assertThat(processor.process(event("Very long update text", "alice")))
                .hasValueSatisfying(processed -> assertThat(processed.getText()).isEqualTo("summary"));

        assertThat(summarizer.calls()).isEqualTo(1);
    }

    @Test
    void process_whenNotificationIsNotLinkUpdate_passesWithoutFiltering() {
        LinkUpdateProcessor processor = processor(properties());

        BotNotificationEvent event = BotNotificationEvent.newBuilder()
                .setType(NotificationEventType.PROCESSING_FAILURE_REPORT)
                .setText("short")
                .setAuthor("bot-user")
                .setTgChatIds(List.of(100L))
                .build();

        assertThat(processor.process(event)).containsSame(event);
    }

    @Test
    void process_whenUpdateContainsHighKeyword_setsHighPriority() {
        LinkUpdateProcessor processor = processor(properties());

        assertThat(processor.process(event("critical security update", "alice")))
                .hasValueSatisfying(
                        processed -> assertThat(processed.getPriority()).isEqualTo(NotificationPriority.HIGH));
    }

    @Test
    void process_whenUpdateContainsLowKeyword_setsLowPriority() {
        LinkUpdateProcessor processor = processor(properties());

        assertThat(processor.process(event("minor docs update", "alice")))
                .hasValueSatisfying(
                        processed -> assertThat(processed.getPriority()).isEqualTo(NotificationPriority.LOW));
    }

    private static LinkUpdateProcessor processor(AiAgentProperties properties) {
        return processor(properties, new RecordingSummarizer());
    }

    private static LinkUpdateProcessor processor(AiAgentProperties properties, RecordingSummarizer summarizer) {
        return new LinkUpdateProcessor(
                new UpdateFilter(List.of(
                        new MinLengthUpdateFilterRule(properties),
                        new ExcludedAuthorUpdateFilterRule(properties),
                        new StopWordsUpdateFilterRule(properties))),
                summarizer,
                properties,
                new UpdatePrioritizer(properties));
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getFiltering().setStopWords(List.of("spam", "ads", "promo"));
        properties.getFiltering().setExcludedAuthors(List.of("bot-user"));
        properties.getFiltering().setMinLength(10);
        properties.getSummarization().setThreshold(100);
        properties.getPrioritization().setHighKeywords(List.of("critical", "urgent", "breaking", "security"));
        properties.getPrioritization().setLowKeywords(List.of("minor", "typo", "chore", "docs"));

        return properties;
    }

    private static BotNotificationEvent event(String text, String author) {
        return BotNotificationEvent.newBuilder()
                .setType(NotificationEventType.LINK_UPDATE)
                .setText(text)
                .setAuthor(author)
                .setTgChatIds(List.of(100L))
                .setPriority(NotificationPriority.MEDIUM)
                .build();
    }
}
