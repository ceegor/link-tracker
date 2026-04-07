package backend.academy.linktracker.scrapper.bot.dto;

import backend.academy.linktracker.scrapper.util.Lists;
import java.net.URI;
import java.util.List;

public record LinkUpdate(long id, URI url, String description, List<Long> tgChatIds) {
    public LinkUpdate {
        tgChatIds = Lists.copyOrEmpty(tgChatIds);
    }
}
