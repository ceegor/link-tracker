package backend.academy.linktracker.scrapper.bot.outbox;

public enum NotificationOutboxStatus {
    NEW,
    PROCESSING,
    SENT,
    FAILED
}
