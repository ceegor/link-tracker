package backend.academy.linktracker.ai.summarization;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class TruncatingSummarizerTest {

    @Test
    void summarize_whenTextIsLongerThanThreshold_truncatesText() {
        TruncatingSummarizer summarizer = new TruncatingSummarizer(10);

        assertThat(summarizer.summarize("Very long update text")).isEqualTo("Very long ...");
    }

    @Test
    void summarize_whenTextIsShorterThanThreshold_returnsOriginalText() {
        TruncatingSummarizer summarizer = new TruncatingSummarizer(100);

        assertThat(summarizer.summarize("Short update")).isEqualTo("Short update");
    }
}
