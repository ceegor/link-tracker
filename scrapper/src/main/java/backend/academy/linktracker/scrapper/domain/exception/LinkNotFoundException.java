package backend.academy.linktracker.scrapper.domain.exception;

import java.net.URI;

public class LinkNotFoundException extends RuntimeException {
    public LinkNotFoundException(long chatId, URI link) {
        super("Link not found for chatId=" + chatId + ": " + link);
    }
}
