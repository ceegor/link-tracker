package backend.academy.linktracker.scrapper.domain.exception;

public class TagAlreadyExistsException extends RuntimeException {
    public TagAlreadyExistsException(long chatId, String name) {
        super("Tag already exists: chatId=" + chatId + ", name=" + name);
    }
}
