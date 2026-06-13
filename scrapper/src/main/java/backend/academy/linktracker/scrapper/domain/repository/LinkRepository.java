package backend.academy.linktracker.scrapper.domain.repository;

import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import java.net.URI;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LinkRepository {
    Optional<Long> findIdByUrl(URI url);

    long save(URI url);

    void deleteById(long linkId);

    boolean updateLastUpdated(long linkId, Instant lastUpdated);

    Collection<MonitoredLink> findAllMonitoredLinks();

    List<MonitoredLink> findMonitoredLinksBatch(long afterLinkId, int limit);

    long countMonitoredLinksByHost(String host);
}
