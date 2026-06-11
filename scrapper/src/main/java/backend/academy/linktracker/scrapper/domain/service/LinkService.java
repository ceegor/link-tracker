package backend.academy.linktracker.scrapper.domain.service;

import static backend.academy.linktracker.scrapper.configuration.LinksCacheConfiguration.LINKS_CACHE_NAME;

import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.api.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.ReplaceLinkTagsRequest;
import backend.academy.linktracker.scrapper.domain.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.InvalidTagAssignmentException;
import backend.academy.linktracker.scrapper.domain.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.scrapper.domain.exception.LinkNotFoundException;
import backend.academy.linktracker.scrapper.domain.model.Tag;
import backend.academy.linktracker.scrapper.domain.model.TrackedLink;
import backend.academy.linktracker.scrapper.domain.repository.*;
import backend.academy.linktracker.scrapper.util.RepositorySanitizers;
import backend.academy.linktracker.scrapper.util.UriNormalizer;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class LinkService {

    private final ChatRepository chatRepository;
    private final LinkRepository linkRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final TagRepository tagRepository;
    private final FilterRepository filterRepository;
    private final RepositorySanitizers repositorySanitizers;
    private final UriNormalizer uriNormalizer;

    public LinkService(
            ChatRepository chatRepository,
            LinkRepository linkRepository,
            SubscriptionRepository subscriptionRepository,
            TagRepository tagRepository,
            FilterRepository filterRepository,
            RepositorySanitizers repositorySanitizers,
            UriNormalizer uriNormalizer) {
        this.chatRepository = chatRepository;
        this.linkRepository = linkRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.tagRepository = tagRepository;
        this.filterRepository = filterRepository;
        this.repositorySanitizers = repositorySanitizers;
        this.uriNormalizer = uriNormalizer;
    }

    @Cacheable(cacheNames = LINKS_CACHE_NAME, key = "#chatId")
    @Transactional(readOnly = true)
    public ListLinksResponse getLinks(long chatId) {
        ensureChatExists(chatId);

        List<LinkResponse> links = subscriptionRepository.findTrackedLinksByChatId(chatId).stream()
                .map(this::toResponse)
                .toList();

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("size", links.size())
                .log("Get links");

        return new ListLinksResponse(links, links.size());
    }

    @CacheEvict(cacheNames = LINKS_CACHE_NAME, key = "#chatId")
    @Transactional
    public LinkResponse addLink(long chatId, AddLinkRequest request) {
        ensureChatExists(chatId);

        URI normalized = uriNormalizer.normalize(request.link());
        List<String> safeTags = sanitizeNames(request.tags());
        List<String> safeFilters = sanitizeNames(request.filters());

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("url", normalized)
                .log("Add link");

        long linkId = linkRepository.findIdByUrl(normalized).orElseGet(() -> saveOrLoadLinkId(normalized));

        if (subscriptionRepository.existsByChatIdAndLinkId(chatId, linkId)) {
            throw new LinkAlreadyTrackedException(chatId, normalized);
        }

        long subscriptionId;
        try {
            subscriptionId = subscriptionRepository.save(chatId, linkId);
        } catch (DataIntegrityViolationException ex) {
            throw new LinkAlreadyTrackedException(chatId, normalized);
        }

        subscriptionRepository.replaceTagIds(subscriptionId, resolveTagIds(chatId, safeTags));
        subscriptionRepository.replaceFilterIds(subscriptionId, resolveFilterIds(safeFilters));

        TrackedLink trackedLink = subscriptionRepository
                .findTrackedLinkByChatIdAndLinkId(chatId, linkId)
                .orElseThrow(() -> new IllegalStateException("Tracked link not found after save"));

        return toResponse(trackedLink);
    }

    @CacheEvict(cacheNames = LINKS_CACHE_NAME, key = "#chatId")
    @Transactional
    public LinkResponse removeLink(long chatId, RemoveLinkRequest request) {
        ensureChatExists(chatId);

        URI normalized = uriNormalizer.normalize(request.link());

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("url", normalized)
                .log("Remove link");

        long linkId =
                linkRepository.findIdByUrl(normalized).orElseThrow(() -> new LinkNotFoundException(chatId, normalized));

        TrackedLink trackedLink = subscriptionRepository
                .findTrackedLinkByChatIdAndUrl(chatId, normalized)
                .orElseThrow(() -> new LinkNotFoundException(chatId, normalized));

        long subscriptionId = subscriptionRepository
                .findSubscriptionIdByChatIdAndLinkId(chatId, linkId)
                .orElseThrow(() -> new LinkNotFoundException(chatId, normalized));

        subscriptionRepository.deleteById(subscriptionId);

        if (subscriptionRepository.countByLinkId(linkId) == 0) {
            linkRepository.deleteById(linkId);
        }

        return toResponse(trackedLink);
    }

    @CacheEvict(cacheNames = LINKS_CACHE_NAME, key = "#chatId")
    @Transactional
    public LinkResponse replaceTags(long chatId, long linkId, ReplaceLinkTagsRequest request) {
        ensureChatExists(chatId);

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("linkId", linkId)
                .addKeyValue("tagIds", request.tagIds())
                .log("Replace tags");

        long subscriptionId = subscriptionRepository
                .findSubscriptionIdByChatIdAndLinkId(chatId, linkId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Subscription not found for chatId=" + chatId + ", linkId=" + linkId));

        List<Long> safeTagIds = repositorySanitizers.sanitizeIds(request.tagIds());
        List<Tag> tags = safeTagIds.isEmpty() ? List.of() : tagRepository.findAllByChatIdAndIdIn(chatId, safeTagIds);

        if (tags.size() != safeTagIds.size()) {
            throw new InvalidTagAssignmentException(chatId, safeTagIds);
        }

        subscriptionRepository.replaceTagIds(subscriptionId, safeTagIds);

        TrackedLink trackedLink = subscriptionRepository
                .findTrackedLinkByChatIdAndLinkId(chatId, linkId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Link not found for chatId=" + chatId + ", linkId=" + linkId));

        return toResponse(trackedLink);
    }

    private void ensureChatExists(long chatId) {
        if (!chatRepository.existsById(chatId)) {
            throw new ChatNotFoundException(chatId);
        }
    }

    private long saveOrLoadLinkId(URI url) {
        try {
            return linkRepository.save(url);
        } catch (DataIntegrityViolationException ex) {
            return linkRepository.findIdByUrl(url).orElseThrow(() -> ex);
        }
    }

    private List<Long> resolveTagIds(long chatId, List<String> names) {
        if (names.isEmpty()) {
            return List.of();
        }

        Map<String, Long> idsByName = new LinkedHashMap<>();
        for (Tag tag : tagRepository.findAllByChatIdAndNameIn(chatId, names)) {
            idsByName.put(tag.name(), tag.id());
        }

        List<Long> result = new ArrayList<>(names.size());
        for (String name : names) {
            Long id = idsByName.get(name);
            if (id == null) {
                id = saveOrLoadTagId(chatId, name);
                idsByName.put(name, id);
            }
            result.add(id);
        }

        return List.copyOf(result);
    }

    private long resolveFilterId(String name) {
        return filterRepository.findIdByName(name).orElseGet(() -> saveOrLoadFilterId(name));
    }

    private List<Long> resolveFilterIds(List<String> names) {
        if (names.isEmpty()) {
            return List.of();
        }

        List<Long> result = new ArrayList<>(names.size());
        for (String name : names) {
            result.add(resolveFilterId(name));
        }

        return List.copyOf(result);
    }

    private long saveOrLoadTagId(long chatId, String name) {
        try {
            return tagRepository.save(chatId, name).id();
        } catch (DataIntegrityViolationException ex) {
            return tagRepository.findByChatIdAndName(chatId, name).map(Tag::id).orElseThrow(() -> ex);
        }
    }

    private long saveOrLoadFilterId(String name) {
        try {
            return filterRepository.save(name);
        } catch (DataIntegrityViolationException ex) {
            return filterRepository.findIdByName(name).orElseThrow(() -> ex);
        }
    }

    private LinkResponse toResponse(TrackedLink trackedLink) {
        return new LinkResponse(trackedLink.id(), trackedLink.url(), trackedLink.tags(), trackedLink.filters());
    }

    private static List<String> sanitizeNames(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        return values.stream()
                .filter(val -> val != null && !val.isBlank())
                .map(String::trim)
                .collect(java.util.stream.Collectors.collectingAndThen(
                        java.util.stream.Collectors.toCollection(LinkedHashSet::new), List::copyOf));
    }
}
