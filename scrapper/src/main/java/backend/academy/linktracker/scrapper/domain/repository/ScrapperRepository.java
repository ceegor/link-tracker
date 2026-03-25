package backend.academy.linktracker.scrapper.domain.repository;

import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.model.TrackedLink;
import java.net.URI;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface ScrapperRepository {
    void registerChat(long chatId);

    void deleteChat(long chatId);

    List<TrackedLink> getLinks(long chatId);

    TrackedLink addLink(long chatId, URI link, List<String> tags, List<String> filters);

    TrackedLink removeLink(long chatId, URI link);

    Collection<MonitoredLink> findAllMonitoredLinks();

    void updateLastUpdated(long linkId, Instant lastUpdated);

    void clear();
}
