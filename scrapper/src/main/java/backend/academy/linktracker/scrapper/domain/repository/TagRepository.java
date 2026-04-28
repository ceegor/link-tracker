package backend.academy.linktracker.scrapper.domain.repository;

import backend.academy.linktracker.scrapper.domain.model.Tag;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TagRepository {
    List<Tag> findAllByChatId(long chatId);

    Optional<Tag> findByIdAndChatId(long tagId, long chatId);

    Optional<Tag> findByChatIdAndName(long chatId, String name);

    boolean existsByChatIdAndName(long chatId, String name);

    Tag save(long chatId, String name);

    Optional<Tag> updateName(long chatId, long tagId, String name);

    List<Tag> findAllByChatIdAndNameIn(long chatId, Collection<String> names);

    List<Tag> findAllByChatIdAndIdIn(long chatId, Collection<Long> ids);

    boolean deleteByIdAndChatId(long tagId, long chatId);
}
