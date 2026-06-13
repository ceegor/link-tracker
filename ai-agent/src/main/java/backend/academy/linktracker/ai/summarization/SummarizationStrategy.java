package backend.academy.linktracker.ai.summarization;

import java.util.Optional;

public interface SummarizationStrategy {
    Optional<String> trySummarize(String text);
}
