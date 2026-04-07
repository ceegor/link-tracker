package backend.academy.linktracker.scrapper.domain.exception;

public class TagNotFoundException extends RuntimeException {
    public TagNotFoundException(long chatId, long tagId) {
        super("Tag not found: chatId=" + chatId + ", tagId=" + tagId);
    }
}
