package backend.academy.linktracker.scrapper.api.controller;

import backend.academy.linktracker.scrapper.api.dto.CreateTagRequest;
import backend.academy.linktracker.scrapper.api.dto.ListTagsResponse;
import backend.academy.linktracker.scrapper.api.dto.RenameTagRequest;
import backend.academy.linktracker.scrapper.api.dto.TagResponse;
import backend.academy.linktracker.scrapper.domain.service.CachedTagService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tags")
public class TagsController {

    private static final String TG_CHAT_HEADER = "Tg-Chat-Id";

    private final CachedTagService tagService;

    public TagsController(CachedTagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public ResponseEntity<ListTagsResponse> getAll(@RequestHeader(TG_CHAT_HEADER) long chatId) {
        return ResponseEntity.ok(tagService.getTags(chatId));
    }

    @PostMapping
    public ResponseEntity<TagResponse> create(
            @RequestHeader(TG_CHAT_HEADER) long chatId, @Valid @RequestBody CreateTagRequest request) {
        return ResponseEntity.ok(tagService.createTag(chatId, request));
    }

    @PutMapping("/{tagId}")
    public ResponseEntity<TagResponse> rename(
            @RequestHeader(TG_CHAT_HEADER) long chatId,
            @PathVariable long tagId,
            @Valid @RequestBody RenameTagRequest request) {
        return ResponseEntity.ok(tagService.renameTag(chatId, tagId, request));
    }

    @DeleteMapping("/{tagId}")
    public ResponseEntity<Void> delete(@RequestHeader(TG_CHAT_HEADER) long chatId, @PathVariable long tagId) {
        tagService.deleteTag(chatId, tagId);
        return ResponseEntity.ok().build();
    }
}
