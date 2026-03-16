package backend.academy.linktracker.scrapper.bot.dto;

import java.net.URI;
import java.util.List;

public record LinkUpdate(long id, URI url, String description, List<Long> tgChatIds) {
    public LinkUpdate {
        tgChatIds = tgChatIds == null ? List.of() : List.copyOf(tgChatIds);
    }
}
