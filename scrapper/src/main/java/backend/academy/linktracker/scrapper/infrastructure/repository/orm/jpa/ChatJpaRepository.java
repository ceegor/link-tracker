package backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa;

import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.ChatEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatJpaRepository extends JpaRepository<ChatEntity, Long> {}
