package backend.academy.linktracker.scrapper.domain.service;

import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.api.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.ReplaceLinkTagsRequest;
import org.springframework.stereotype.Service;

@Service
public class CachedLinkService {

    private final LinkService linkService;
    private final LinksResponseCache linksResponseCache;

    public CachedLinkService(LinkService linkService, LinksResponseCache linksResponseCache) {
        this.linkService = linkService;
        this.linksResponseCache = linksResponseCache;
    }

    public ListLinksResponse getLinks(long chatId) {
        return linksResponseCache.get(chatId, () -> linkService.getLinks(chatId));
    }

    public LinkResponse addLink(long chatId, AddLinkRequest request) {
        LinkResponse linkResponse = linkService.addLink(chatId, request);
        linksResponseCache.evict(chatId);
        return linkResponse;
    }

    public LinkResponse removeLink(long chatId, RemoveLinkRequest request) {
        LinkResponse linkResponse = linkService.removeLink(chatId, request);
        linksResponseCache.evict(chatId);
        return linkResponse;
    }

    public LinkResponse replaceTags(long chatId, long linkId, ReplaceLinkTagsRequest request) {
        LinkResponse linkResponse = linkService.replaceTags(chatId, linkId, request);
        linksResponseCache.evict(chatId);
        return linkResponse;
    }
}
