package backend.academy.linktracker.bot.scrapper;

import backend.academy.linktracker.bot.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.bot.scrapper.dto.LinkResponse;
import backend.academy.linktracker.bot.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.bot.scrapper.dto.RemoveLinkRequest;

public interface ScrapperClient {
    void registerChat(long chatId);

    ListLinksResponse getLinks(long chatId);

    LinkResponse addLink(long chatId, AddLinkRequest request);

    LinkResponse removeLink(long chatId, RemoveLinkRequest request);
}
