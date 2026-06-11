package backend.academy.linktracker.scrapper.domain.service;

import static backend.academy.linktracker.scrapper.configuration.LinksCacheConfiguration.LINKS_CACHE_NAME;

import backend.academy.linktracker.scrapper.domain.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.domain.repository.ChatRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class ChatService {

    private final ChatRepository chatRepository;

    public ChatService(ChatRepository chatRepository) {
        this.chatRepository = chatRepository;
    }

    @Transactional
    public void registerChat(long chatId) {
        log.atInfo().addKeyValue("chatId", chatId).log("Register chat");

        if (chatRepository.existsById(chatId)) {
            throw new ChatAlreadyExistsException(chatId);
        }

        try {
            chatRepository.save(chatId);
        } catch (DataIntegrityViolationException ex) {
            throw new ChatAlreadyExistsException(chatId);
        }
    }

    @CacheEvict(cacheNames = LINKS_CACHE_NAME, key = "#chatId")
    @Transactional
    public void deleteChat(long chatId) {
        log.atInfo().addKeyValue("chatId", chatId).log("Delete chat");

        if (!chatRepository.existsById(chatId)) {
            throw new ChatNotFoundException(chatId);
        }

        chatRepository.deleteById(chatId);
    }
}
