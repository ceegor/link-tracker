package backend.academy.linktracker.scrapper.bot.dto;

import backend.academy.linktracker.scrapper.util.Lists;
import java.util.List;

public record BotNotification(NotificationType type, String text, List<Long> tgChatIds) {
    public BotNotification {
        tgChatIds = Lists.copyOrEmpty(tgChatIds);
    }
}
