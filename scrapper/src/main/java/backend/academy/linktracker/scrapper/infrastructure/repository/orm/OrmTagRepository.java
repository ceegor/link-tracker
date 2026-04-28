package backend.academy.linktracker.scrapper.infrastructure.repository.orm;

import backend.academy.linktracker.scrapper.domain.model.Tag;
import backend.academy.linktracker.scrapper.domain.repository.TagRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.ChatEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.TagEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.TagJpaRepository;
import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "ORM")
public class OrmTagRepository implements TagRepository {

    private final TagJpaRepository tagJpaRepository;
    private final EntityManager entityManager;

    public OrmTagRepository(TagJpaRepository tagJpaRepository, EntityManager entityManager) {
        this.tagJpaRepository = tagJpaRepository;
        this.entityManager = entityManager;
    }

    @Override
    public List<Tag> findAllByChatId(long chatId) {
        return tagJpaRepository.findAllByChatIdOrderById(chatId).stream()
                .map(this::toTag)
                .toList();
    }

    @Override
    public Optional<Tag> findByIdAndChatId(long tagId, long chatId) {
        return tagJpaRepository.findByIdAndChatId(tagId, chatId).map(this::toTag);
    }

    @Override
    public Optional<Tag> findByChatIdAndName(long chatId, String name) {
        return tagJpaRepository.findByChatIdAndName(chatId, name).map(this::toTag);
    }

    @Override
    public boolean existsByChatIdAndName(long chatId, String name) {
        return tagJpaRepository.existsByChatIdAndName(chatId, name);
    }

    @Override
    public Tag save(long chatId, String name) {
        ChatEntity chatRef = entityManager.getReference(ChatEntity.class, chatId);
        TagEntity saved = tagJpaRepository.save(new TagEntity(chatRef, name));
        return toTag(saved);
    }

    @Override
    public Optional<Tag> updateName(long chatId, long tagId, String name) {
        TagEntity entity = tagJpaRepository.findByIdAndChatId(tagId, chatId).orElse(null);
        if (entity == null) {
            return Optional.empty();
        }

        entity.setName(name);
        return Optional.of(toTag(tagJpaRepository.save(entity)));
    }

    @Override
    public List<Tag> findAllByChatIdAndNameIn(long chatId, Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }

        return tagJpaRepository.findAllByChatIdAndNameIn(chatId, names).stream()
                .map(this::toTag)
                .toList();
    }

    @Override
    public List<Tag> findAllByChatIdAndIdIn(long chatId, Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        return tagJpaRepository.findAllByChatIdAndIdIn(chatId, ids).stream()
                .map(this::toTag)
                .toList();
    }

    @Override
    public boolean deleteByIdAndChatId(long tagId, long chatId) {
        TagEntity entity = tagJpaRepository.findByIdAndChatId(tagId, chatId).orElse(null);
        if (entity == null) {
            return false;
        }

        tagJpaRepository.delete(entity);
        return true;
    }

    private Tag toTag(TagEntity entity) {
        return new Tag(entity.getId(), entity.getName());
    }
}
