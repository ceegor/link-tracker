package backend.academy.linktracker.scrapper.domain.repository;

import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import java.time.Instant;
import java.util.Collection;

public interface MonitoringRepository {
    Collection<MonitoredLink> findAllMonitoredLinks();

    void updateLastUpdated(long linkId, Instant lastUpdated);
}
