package backend.academy.linktracker.scrapper.domain.exception;

import java.util.List;

public class InvalidTagAssignmentException extends RuntimeException {
    public InvalidTagAssignmentException(long chatId, List<Long> tagIds) {
        super("Some tags do not belong to chat: " + chatId + ", tagIds=" + tagIds);
    }
}
