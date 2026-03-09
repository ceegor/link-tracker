package backend.academy.linktracker.scrapper.domain.exception;

import java.net.URI;

public class LinkAlreadyTrackedException extends RuntimeException {
    public LinkAlreadyTrackedException(long chatId, URI link) {
        super("Link already tracked for chatId=" + chatId + ": " + link);
    }
}
