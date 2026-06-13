package backend.academy.linktracker.ai.summarization;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class TruncatingSummarizerTest {

    @Test
    void summarize_whenTextIsLongerThanThreshold_truncatesText() {
        TruncatingSummarizer summarizer = new TruncatingSummarizer(10);

        assertThat(summarizer.trySummarize("Very long update text")).hasValue("Very long ...");
    }

    @Test
    void summarize_whenTextIsShorterThanThreshold_returnsOriginalText() {
        TruncatingSummarizer summarizer = new TruncatingSummarizer(100);

        assertThat(summarizer.trySummarize("Short update")).hasValue("Short update");
    }
}
