package backend.academy.linktracker.ai.summarization;

public class TruncatingSummarizer implements Summarizer {

    private final int threshold;

    public TruncatingSummarizer(int threshold) {
        this.threshold = threshold;
    }

    @Override
    public String summarize(String text) {
        if (text == null || text.length() <= threshold) {
            return text;
        }

        return text.substring(0, threshold) + "...";
    }
}
