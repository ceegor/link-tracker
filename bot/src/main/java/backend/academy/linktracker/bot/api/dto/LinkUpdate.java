package backend.academy.linktracker.bot.api.dto;

import backend.academy.linktracker.bot.util.Lists;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.List;

public record LinkUpdate(
        @NotNull Long id,
        @NotNull URI url,
        String description,
        @NotEmpty List<@NotNull Long> tgChatIds) {
    public LinkUpdate {
        tgChatIds = Lists.copyOrEmpty(tgChatIds);
    }
}
