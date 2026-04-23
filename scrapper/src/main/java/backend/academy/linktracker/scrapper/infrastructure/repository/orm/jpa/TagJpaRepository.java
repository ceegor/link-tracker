package backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa;

import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.TagEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagJpaRepository extends JpaRepository<TagEntity, Long> {
    List<TagEntity> findAllByChatIdOrderById(long chatId);

    Optional<TagEntity> findByIdAndChatId(long tagId, long chatId);

    Optional<TagEntity> findByChatIdAndName(long chatId, String name);

    boolean existsByChatIdAndName(long chatId, String name);

    List<TagEntity> findAllByChatIdAndNameIn(long chatId, Collection<String> names);

    List<TagEntity> findAllByChatIdAndIdIn(long chatId, Collection<Long> ids);
}
