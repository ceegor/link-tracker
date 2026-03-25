package backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa;

import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.LinkEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LinkJpaRepository extends JpaRepository<LinkEntity, Long> {
    Optional<LinkEntity> findByUrl(String url);
}
