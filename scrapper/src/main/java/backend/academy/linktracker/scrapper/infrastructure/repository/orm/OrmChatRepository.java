package backend.academy.linktracker.scrapper.infrastructure.repository.orm;

import backend.academy.linktracker.scrapper.domain.repository.ChatRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.ChatEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.ChatJpaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "ORM")
public class OrmChatRepository implements ChatRepository {

    private final ChatJpaRepository chatJpaRepository;

    public OrmChatRepository(ChatJpaRepository chatJpaRepository) {
        this.chatJpaRepository = chatJpaRepository;
    }

    @Override
    public boolean existsById(long chatId) {
        return chatJpaRepository.existsById(chatId);
    }

    @Override
    public void save(long chatId) {
        chatJpaRepository.save(new ChatEntity(chatId));
    }

    @Override
    public void deleteById(long chatId) {
        chatJpaRepository.deleteById(chatId);
    }
}
