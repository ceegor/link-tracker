package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.scrapper.bot.dto.LinkUpdate;

public interface BotClient {
    void sendUpdate(LinkUpdate linkUpdate);
}
