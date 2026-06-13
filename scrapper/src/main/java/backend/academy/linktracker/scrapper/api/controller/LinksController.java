package backend.academy.linktracker.scrapper.api.controller;

import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.api.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.ReplaceLinkTagsRequest;
import backend.academy.linktracker.scrapper.domain.service.LinkService;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
@RequestMapping("/links")
public class LinksController {

    private static final String TG_CHAT_HEADER = "Tg-Chat-Id";

    private final LinkService linkService;
    private final ScrapperMetrics metrics;

    @GetMapping
    public ResponseEntity<ListLinksResponse> getAll(@RequestHeader(TG_CHAT_HEADER) long chatId) {
        metrics.incrementApiRequests("links_get");
        return ResponseEntity.ok(metrics.recordRequestDuration(
            "database",
            "links",
            () -> linkService.getLinks(chatId)));
    }

    @PostMapping
    public ResponseEntity<LinkResponse> add(
        @RequestHeader(TG_CHAT_HEADER) long chatId, @Valid @RequestBody AddLinkRequest request) {
        metrics.incrementApiRequests("links_post");
        return ResponseEntity.ok(metrics.recordRequestDuration(
            "database",
            "links",
            () -> linkService.addLink(chatId, request)));
    }

    @PutMapping("/{linkId}/tags")
    public ResponseEntity<LinkResponse> replaceTags(
        @RequestHeader(TG_CHAT_HEADER) long chatId,
        @PathVariable long linkId,
        @Valid @RequestBody ReplaceLinkTagsRequest request) {
        metrics.incrementApiRequests("links_put_tags");
        return ResponseEntity.ok(metrics.recordRequestDuration(
            "database",
            "links",
            () -> linkService.replaceTags(chatId, linkId, request)));
    }

    @DeleteMapping
    public ResponseEntity<LinkResponse> remove(
        @RequestHeader(TG_CHAT_HEADER) long chatId, @Valid @RequestBody RemoveLinkRequest request) {
        metrics.incrementApiRequests("links_delete");
        return ResponseEntity.ok(metrics.recordRequestDuration(
            "database",
            "links",
            () -> linkService.removeLink(chatId, request)));
    }
}
