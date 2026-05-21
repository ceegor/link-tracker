package backend.academy.linktracker.scrapper.bot.dto;

import backend.academy.linktracker.scrapper.util.Lists;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record BotNotification(
        NotificationType type, String text, @Nullable String author, List<Long> tgChatIds) {
    public BotNotification {
        tgChatIds = Lists.copyOrEmpty(tgChatIds);
    }

    public BotNotification(NotificationType type, String text, List<Long> thChatIds) {
        this(type, text, null, thChatIds);
    }
}
