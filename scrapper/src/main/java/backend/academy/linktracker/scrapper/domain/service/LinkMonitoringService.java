package backend.academy.linktracker.scrapper.domain.service;

import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.repository.LinkRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LinkMonitoringService {

    private final LinkRepository linkRepository;

    public LinkMonitoringService(LinkRepository linkRepository) {
        this.linkRepository = linkRepository;
    }

    @Transactional(readOnly = true)
    public Collection<MonitoredLink> findAllMonitoredLinks() {
        return linkRepository.findAllMonitoredLinks();
    }

    @Transactional(readOnly = true)
    public List<MonitoredLink> findMonitoredLinksBatch(long afterLinkId, int limit) {
        return linkRepository.findMonitoredLinksBatch(afterLinkId, limit);
    }

    @Transactional
    public void updateLastUpdated(long linkId, Instant lastUpdated) {
        if (!linkRepository.updateLastUpdated(linkId, lastUpdated)) {
            throw new IllegalArgumentException("Link not found: " + linkId);
        }
    }
}
