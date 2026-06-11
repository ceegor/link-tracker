package backend.academy.linktracker.scrapper.domain.service;

import static backend.academy.linktracker.scrapper.configuration.LinksCacheConfiguration.LINKS_CACHE_NAME;

import backend.academy.linktracker.scrapper.api.dto.CreateTagRequest;
import backend.academy.linktracker.scrapper.api.dto.ListTagsResponse;
import backend.academy.linktracker.scrapper.api.dto.RenameTagRequest;
import backend.academy.linktracker.scrapper.api.dto.TagResponse;
import backend.academy.linktracker.scrapper.domain.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.TagAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.TagNotFoundException;
import backend.academy.linktracker.scrapper.domain.repository.ChatRepository;
import backend.academy.linktracker.scrapper.domain.repository.TagRepository;
import backend.academy.linktracker.scrapper.util.RepositorySanitizers;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class TagService {

    private final ChatRepository chatRepository;
    private final TagRepository tagRepository;
    private final RepositorySanitizers repositorySanitizers;

    public TagService(
            ChatRepository chatRepository, TagRepository tagRepository, RepositorySanitizers repositorySanitizers) {
        this.chatRepository = chatRepository;
        this.tagRepository = tagRepository;
        this.repositorySanitizers = repositorySanitizers;
    }

    @Transactional(readOnly = true)
    public ListTagsResponse getTags(long chatId) {
        ensureChatExists(chatId);

        List<TagResponse> tags = tagRepository.findAllByChatId(chatId).stream()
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
        ensureChatExists(chatId);

        String safeName = repositorySanitizers.sanitizeName(request.name());

        log.atInfo().addKeyValue("chatId", chatId).addKeyValue("name", safeName).log("Create tag");

        if (tagRepository.existsByChatIdAndName(chatId, safeName)) {
            throw new TagAlreadyExistsException(chatId, safeName);
        }

        try {
            var tag = tagRepository.save(chatId, safeName);
            return new TagResponse(tag.id(), tag.name());
        } catch (DataIntegrityViolationException ex) {
            throw new TagAlreadyExistsException(chatId, safeName);
        }
    }

    @CacheEvict(cacheNames = LINKS_CACHE_NAME, key = "#chatId")
    @Transactional
    public TagResponse renameTag(long chatId, long tagId, RenameTagRequest request) {
        ensureChatExists(chatId);

        String safeName = repositorySanitizers.sanitizeName(request.name());

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("tagId", tagId)
                .addKeyValue("name", safeName)
                .log("Rename tag");

        var current = tagRepository
                .findByIdAndChatId(tagId, chatId)
                .orElseThrow(() -> new TagNotFoundException(chatId, tagId));

        if (!current.name().equals(safeName) && tagRepository.existsByChatIdAndName(chatId, safeName)) {
            throw new TagAlreadyExistsException(chatId, safeName);
        }

        try {
            var updated = tagRepository
                    .updateName(chatId, tagId, safeName)
                    .orElseThrow(() -> new TagNotFoundException(chatId, tagId));
            return new TagResponse(updated.id(), updated.name());
        } catch (DataIntegrityViolationException ex) {
            throw new TagAlreadyExistsException(chatId, safeName);
        }
    }

    @CacheEvict(cacheNames = LINKS_CACHE_NAME, key = "#chatId")
    @Transactional
    public void deleteTag(long chatId, long tagId) {
        ensureChatExists(chatId);

        log.atInfo().addKeyValue("chatId", chatId).addKeyValue("tagId", tagId).log("Delete tag");

        if (!tagRepository.deleteByIdAndChatId(tagId, chatId)) {
            throw new TagNotFoundException(chatId, tagId);
        }
    }

    private void ensureChatExists(long chatId) {
        if (!chatRepository.existsById(chatId)) {
            throw new ChatNotFoundException(chatId);
        }
    }
}
