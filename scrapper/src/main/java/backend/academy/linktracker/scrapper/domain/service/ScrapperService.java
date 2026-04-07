package backend.academy.linktracker.scrapper.domain.service;

import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.CreateTagRequest;
import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.api.dto.ListTagsResponse;
import backend.academy.linktracker.scrapper.api.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.RenameTagRequest;
import backend.academy.linktracker.scrapper.api.dto.ReplaceLinkTagsRequest;
import backend.academy.linktracker.scrapper.api.dto.TagResponse;
import backend.academy.linktracker.scrapper.domain.repository.ScrapperRepository;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class ScrapperService {

    private final ScrapperRepository repo;

    public ScrapperService(ScrapperRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void registerChat(long chatId) {
        log.atInfo().addKeyValue("chatId", chatId).log("Register chat");
        repo.registerChat(chatId);
    }

    @Transactional
    public void deleteChat(long chatId) {
        log.atInfo().addKeyValue("chatId", chatId).log("Delete chat");
        repo.deleteChat(chatId);
    }

    @Transactional(readOnly = true)
    public ListLinksResponse getLinks(long chatId) {
        List<LinkResponse> links = repo.getLinks(chatId).stream()
                .map(r -> new LinkResponse(r.id(), r.url(), r.tags(), r.filters()))
                .toList();
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("size", links.size())
                .log("Get links");
        return new ListLinksResponse(links, links.size());
    }

    @Transactional
    public LinkResponse addLink(long chatId, AddLinkRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("url", request.link())
                .log("Add link");
        var record = repo.addLink(chatId, request.link(), request.tags(), request.filters());
        return new LinkResponse(record.id(), record.url(), record.tags(), record.filters());
    }

    @Transactional
    public LinkResponse removeLink(long chatId, RemoveLinkRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("url", request.link())
                .log("Remove link");
        var record = repo.removeLink(chatId, request.link());
        return new LinkResponse(record.id(), record.url(), record.tags(), record.filters());
    }

    @Transactional(readOnly = true)
    public ListTagsResponse getTags(long chatId) {
        List<TagResponse> tags = repo.getTags(chatId).stream()
                .map(tag -> new TagResponse(tag.id(), tag.name()))
                .toList();
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("size", tags.size())
                .log("Get tags");
        return new ListTagsResponse(tags, tags.size());
    }

    @Transactional
    public TagResponse createTag(long chatId, CreateTagRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("name", request.name())
                .log("Create tag");

        var tag = repo.createTag(chatId, request.name());
        return new TagResponse(tag.id(), tag.name());
    }

    @Transactional
    public TagResponse renameTag(long chatId, long tagId, RenameTagRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("tagId", tagId)
                .addKeyValue("name", request.name())
                .log("Rename tag");
        var tag = repo.renameTag(chatId, tagId, request.name());
        return new TagResponse(tag.id(), tag.name());
    }

    @Transactional
    public void deleteTag(long chatId, long tagId) {
        log.atInfo().addKeyValue("chatId", chatId).addKeyValue("tagId", tagId).log("Delete tag");
        repo.deleteTag(chatId, tagId);
    }

    @Transactional
    public LinkResponse replaceTags(long chatId, long linkId, ReplaceLinkTagsRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("linkId", linkId)
                .addKeyValue("tagIds", request.tagIds())
                .log("Replace tags");
        var record = repo.replaceTags(chatId, linkId, request.tagIds());
        return new LinkResponse(record.id(), record.url(), record.tags(), record.filters());
    }
}
