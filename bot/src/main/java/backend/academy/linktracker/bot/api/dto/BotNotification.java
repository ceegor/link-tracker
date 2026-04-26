package backend.academy.linktracker.bot.api.dto;

import backend.academy.linktracker.bot.util.Lists;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record BotNotification(
        @NotNull NotificationType type,
        @NotBlank String text,
        @NotEmpty List<@NotNull Long> tgChatIds) {
    public BotNotification {
        tgChatIds = Lists.copyOrEmpty(tgChatIds);
    }
}
