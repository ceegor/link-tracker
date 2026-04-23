package backend.academy.linktracker.scrapper.domain.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FilterRepository {
    Optional<Long> findIdByName(String name);

    List<Long> findIdsByNames(Collection<String> names);

    long save(String name);
}
