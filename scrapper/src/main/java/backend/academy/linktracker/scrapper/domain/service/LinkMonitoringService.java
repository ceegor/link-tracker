package backend.academy.linktracker.scrapper.domain.service;

import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.repository.ScrapperRepository;
import java.time.Instant;
import java.util.Collection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LinkMonitoringService {

    private final ScrapperRepository repo;

    public LinkMonitoringService(ScrapperRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public Collection<MonitoredLink> findAllMonitoredLinks() {
        return repo.findAllMonitoredLinks();
    }

    @Transactional
    public void updateLastUpdated(long linkId, Instant lastUpdated) {
        repo.updateLastUpdated(linkId, lastUpdated);
    }
}
