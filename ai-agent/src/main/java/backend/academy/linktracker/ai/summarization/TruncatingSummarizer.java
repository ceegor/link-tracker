package backend.academy.linktracker.ai.summarization;

import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class TruncatingSummarizer implements SummarizationStrategy {

    private final int threshold;

    @Override
    public Optional<String> trySummarize(String text) {
        if (text == null) {
            return Optional.empty();
        }

        if (text.length() <= threshold) {
            return Optional.of(text);
        }

        return Optional.of(text.substring(0, threshold) + "...");
    }
}
