package backend.academy.linktracker.scrapper.domain.service;

import backend.academy.linktracker.scrapper.api.dto.CreateTagRequest;
import backend.academy.linktracker.scrapper.api.dto.ListTagsResponse;
import backend.academy.linktracker.scrapper.api.dto.RenameTagRequest;
import backend.academy.linktracker.scrapper.api.dto.TagResponse;
import org.springframework.stereotype.Service;

@Service
public class CachedTagService {

    private final TagService tagService;
    private final LinksResponseCache linksResponseCache;

    public CachedTagService(TagService tagService, LinksResponseCache linksResponseCache) {
        this.tagService = tagService;
        this.linksResponseCache = linksResponseCache;
    }

    public ListTagsResponse getTags(long chatId) {
        return tagService.getTags(chatId);
    }

    public TagResponse createTag(long chatId, CreateTagRequest createTagRequest) {
        return tagService.createTag(chatId, createTagRequest);
    }

    public TagResponse renameTag(long chatId, long tagId, RenameTagRequest renameTagRequest) {
        TagResponse tagResponse = tagService.renameTag(chatId, tagId, renameTagRequest);
        linksResponseCache.evict(chatId);
        return tagResponse;
    }

    public void deleteTag(long chatId, long tagId) {
        tagService.deleteTag(chatId, tagId);
        linksResponseCache.evict(chatId);
    }
}
