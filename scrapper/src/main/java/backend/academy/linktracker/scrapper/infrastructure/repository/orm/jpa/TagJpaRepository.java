package backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa;

import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.TagEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagJpaRepository extends JpaRepository<TagEntity, Long> {
    Optional<TagEntity> findByName(String name);

    List<TagEntity> findByNameIn(Collection<String> names);
}
