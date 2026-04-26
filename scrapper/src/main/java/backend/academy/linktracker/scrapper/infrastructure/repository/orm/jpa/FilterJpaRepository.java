package backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa;

import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.FilterEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FilterJpaRepository extends JpaRepository<FilterEntity, Long> {
    Optional<FilterEntity> findByName(String name);

    List<FilterEntity> findByNameIn(Collection<String> names);
}
