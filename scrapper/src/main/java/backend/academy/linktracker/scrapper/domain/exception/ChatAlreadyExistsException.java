package backend.academy.linktracker.scrapper.domain.exception;

public class ChatAlreadyExistsException extends RuntimeException {
    public ChatAlreadyExistsException(long chatId) {
        super("Chat already exists: " + chatId);
    }
}
