package backend.academy.linktracker.ai.domain;

import backend.academy.linktracker.ai.summarization.Summarizer;

public class RecordingSummarizer implements Summarizer {

    private int calls;

    @Override
    public String summarize(String text) {
        calls++;
        return "summary";
    }

    int calls() {
        return calls;
    }
}
