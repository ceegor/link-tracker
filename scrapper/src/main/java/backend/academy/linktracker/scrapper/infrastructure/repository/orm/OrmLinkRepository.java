package backend.academy.linktracker.scrapper.infrastructure.repository.orm;

import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.repository.LinkRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.LinkEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.SubscriptionEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.LinkJpaRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.SubscriptionJpaRepository;
import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "ORM")
public class OrmLinkRepository implements LinkRepository {

    private final LinkJpaRepository linkJpaRepository;
    private final SubscriptionJpaRepository subscriptionJpaRepository;

    public OrmLinkRepository(LinkJpaRepository linkJpaRepository, SubscriptionJpaRepository subscriptionJpaRepository) {
        this.linkJpaRepository = linkJpaRepository;
        this.subscriptionJpaRepository = subscriptionJpaRepository;
    }

    @Override
    public Optional<Long> findIdByUrl(URI url) {
        return linkJpaRepository.findByUrl(url.toString()).map(LinkEntity::getId);
    }

    @Override
    public long save(URI url) {
        return linkJpaRepository.save(new LinkEntity(url.toString())).getId();
    }

    @Override
    public void deleteById(long linkId) {
        linkJpaRepository.deleteById(linkId);
    }

    @Override
    public boolean updateLastUpdated(long linkId, Instant lastUpdated) {
        LinkEntity entity = linkJpaRepository.findById(linkId).orElse(null);
        if (entity == null) {
            return false;
        }

        entity.setLastUpdatedAt(toOffsetDateTime(lastUpdated));
        linkJpaRepository.save(entity);
        return true;
    }

    @Override
    public Collection<MonitoredLink> findAllMonitoredLinks() {
        return subscriptionJpaRepository.findAllWithChatAndLink().stream()
                .collect(Collectors.groupingBy(
                        subscription -> subscription.getLink().getId()))
                .values()
                .stream()
                .map(this::toMonitoredLink)
                .sorted(Comparator.comparingLong(MonitoredLink::id))
                .toList();
    }

    @Override
    public List<MonitoredLink> findMonitoredLinksBatch(long afterLinkId, int limit) {
        List<LinkEntity> links =
                linkJpaRepository.findByIdGreaterThanOrderByIdAsc(afterLinkId, PageRequest.of(0, limit));

        if (links.isEmpty()) {
            return List.of();
        }

        List<Long> linkIds = links.stream().map(LinkEntity::getId).toList();

        Map<Long, List<SubscriptionEntity>> subscriptionsByLinkId =
                subscriptionJpaRepository.findAllByLinkIdInWithChatAndLink(linkIds).stream()
                        .collect(Collectors.groupingBy(
                                subscription -> subscription.getLink().getId()));

        return links.stream()
                .map(link -> {
                    List<SubscriptionEntity> subscriptions =
                            subscriptionsByLinkId.getOrDefault(link.getId(), List.of());

                    List<Long> chatIds = subscriptions.stream()
                            .map(subscription -> subscription.getChat().getId())
                            .sorted()
                            .toList();

                    return new MonitoredLink(
                            link.getId(), URI.create(link.getUrl()), chatIds, toInstant(link.getLastUpdatedAt()));
                })
                .filter(link -> !link.chatIds().isEmpty())
                .toList();
    }

    @Override
    public long countMonitoredLinksByHost(String host) {
        return subscriptionJpaRepository.countDistinctLinksByHost(host);
    }

    private MonitoredLink toMonitoredLink(List<SubscriptionEntity> subscriptions) {
        SubscriptionEntity first = subscriptions.getFirst();
        LinkEntity link = first.getLink();

        List<Long> chatIds = subscriptions.stream()
                .map(subscription -> subscription.getChat().getId())
                .sorted()
                .toList();

        return new MonitoredLink(link.getId(), URI.create(link.getUrl()), chatIds, toInstant(link.getLastUpdatedAt()));
    }

    private static OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    private static Instant toInstant(OffsetDateTime dateTime) {
        return dateTime == null ? null : dateTime.toInstant();
    }
}
