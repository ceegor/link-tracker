package backend.academy.linktracker.scrapper.infrastructure.repository.orm;

import backend.academy.linktracker.scrapper.domain.repository.FilterRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.FilterEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.FilterJpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "ORM")
public class OrmFilterRepository implements FilterRepository {

    private final FilterJpaRepository filterJpaRepository;

    public OrmFilterRepository(FilterJpaRepository filterJpaRepository) {
        this.filterJpaRepository = filterJpaRepository;
    }

    @Override
    public Optional<Long> findIdByName(String name) {
        return filterJpaRepository.findByName(name).map(FilterEntity::getId);
    }

    @Override
    public List<Long> findIdsByNames(Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }

        return filterJpaRepository.findByNameIn(names).stream()
                .map(FilterEntity::getId)
                .toList();
    }

    @Override
    public long save(String name) {
        return filterJpaRepository.save(new FilterEntity(name)).getId();
    }
}
