package backend.academy.linktracker.ai.summarization;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class ChainSummarizer implements Summarizer {
    private final List<SummarizationStrategy> strategies;

    @Override
    public String summarize(String text) {
        for (SummarizationStrategy strategy : strategies) {
            try {
                var summary = strategy.trySummarize(text);
                if (summary.isPresent()) {
                    return summary.orElseThrow();
                }
            } catch (RuntimeException e) {
                log.warn(
                        "Summarization strategy failed: {}", strategy.getClass().getSimpleName(), e);
            }
        }

        return text;
    }
}
