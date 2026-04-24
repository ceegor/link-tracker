package backend.academy.linktracker.scrapper.domain.model;

import org.jspecify.annotations.Nullable;

public record LinkProcessingOutcome(
        int sentUpdates, @Nullable LinkProcessingFailure failure) {

    public static LinkProcessingOutcome success(int sentUpdates) {
        return new LinkProcessingOutcome(sentUpdates, null);
    }

    public static LinkProcessingOutcome failure(LinkProcessingFailure failure) {
        return new LinkProcessingOutcome(0, failure);
    }

    public boolean isSuccess() {
        return failure == null;
    }
}
