package backend.academy.linktracker.scrapper.domain.model;

import backend.academy.linktracker.scrapper.util.Lists;
import java.net.URI;
import java.util.List;

public record LinkProcessingFailure(long linkId, URI url, List<Long> chatIds, String reason) {
    public LinkProcessingFailure {
        chatIds = Lists.copyOrEmpty(chatIds);
        reason = reason == null || reason.isBlank() ? "Unknown error" : reason;
    }
}
