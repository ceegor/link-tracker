package backend.academy.linktracker.scrapper.domain.service;

import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.api.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.domain.repository.InMemoryScrapperRepository;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ScrapperService {

    private final InMemoryScrapperRepository repo;

    public ScrapperService(InMemoryScrapperRepository repo) {
        this.repo = repo;
    }

    public void registerChat(long chatId) {
        log.atInfo().addKeyValue("chatId", chatId).log("Register chat");
        repo.registerChat(chatId);
    }

    public void deleteChat(long chatId) {
        log.atInfo().addKeyValue("chatId", chatId).log("Delete chat");
        repo.deleteChat(chatId);
    }

    public ListLinksResponse getLinks(long chatId) {
        List<LinkResponse> links = repo.getLinks(chatId).stream()
                .map(r -> new LinkResponse(r.globalLinkId(), r.url(), r.tags(), r.filters()))
                .toList();
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("size", links.size())
                .log("Get links");
        return new ListLinksResponse(links, links.size());
    }

    public LinkResponse addLink(long chatId, AddLinkRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("url", request.link())
                .log("Add link");
        var record = repo.addLink(chatId, request.link(), request.tags(), request.filters());
        return new LinkResponse(record.globalLinkId(), record.url(), record.tags(), record.filters());
    }

    public LinkResponse removeLink(long chatId, RemoveLinkRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("url", request.link())
                .log("Remove link");
        var record = repo.removeLink(chatId, request.link());
        return new LinkResponse(record.globalLinkId(), record.url(), record.tags(), record.filters());
    }
}
