package backend.academy.linktracker.bot.api;

import java.util.List;

public class NotificationDeliveryException extends RuntimeException {
    public NotificationDeliveryException(List<Long> failedChatIds, Throwable cause) {
        super("Failed to deliver notification to chat: " + failedChatIds, cause);
    }
}
