package backend.academy.linktracker.scrapper.domain.exception;

public class ChatNotFoundException extends RuntimeException {
    public ChatNotFoundException(long chatId) {
        super("Chat not found: " + chatId);
    }
}
