package backend.academy.linktracker.scrapper.infrastructure.repository.orm;

import backend.academy.linktracker.scrapper.domain.model.TrackedLink;
import backend.academy.linktracker.scrapper.domain.repository.SubscriptionRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.ChatEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.FilterEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.LinkEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.SubscriptionEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.TagEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.SubscriptionJpaRepository;
import jakarta.persistence.EntityManager;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "ORM")
public class OrmSubscriptionRepository implements SubscriptionRepository {

    private final SubscriptionJpaRepository subscriptionJpaRepository;
    private final EntityManager entityManager;

    public OrmSubscriptionRepository(SubscriptionJpaRepository subscriptionJpaRepository, EntityManager entityManager) {
        this.subscriptionJpaRepository = subscriptionJpaRepository;
        this.entityManager = entityManager;
    }

    @Override
    public boolean existsByChatIdAndLinkId(long chatId, long linkId) {
        return subscriptionJpaRepository.existsByChatIdAndLinkId(chatId, linkId);
    }

    @Override
    public long save(long chatId, long linkId) {
        ChatEntity chatRef = entityManager.getReference(ChatEntity.class, chatId);
        LinkEntity linkRef = entityManager.getReference(LinkEntity.class, linkId);
        SubscriptionEntity saved = subscriptionJpaRepository.save(new SubscriptionEntity(chatRef, linkRef));
        return saved.getId();
    }

    @Override
    public Optional<Long> findSubscriptionIdByChatIdAndLinkId(long chatId, long linkId) {
        return subscriptionJpaRepository.findByChatIdAndLinkId(chatId, linkId).map(SubscriptionEntity::getId);
    }

    @Override
    public boolean deleteById(long subscriptionId) {
        if (!subscriptionJpaRepository.existsById(subscriptionId)) {
            return false;
        }

        subscriptionJpaRepository.deleteById(subscriptionId);
        return true;
    }

    @Override
    public long countByLinkId(long linkId) {
        return subscriptionJpaRepository.countByLinkId(linkId);
    }

    @Override
    public List<TrackedLink> findTrackedLinksByChatId(long chatId) {
        return subscriptionJpaRepository.findAllDetailedByChatId(chatId).stream()
                .map(this::toTrackedLink)
                .toList();
    }

    @Override
    public Optional<TrackedLink> findTrackedLinkByChatIdAndUrl(long chatId, URI url) {
        return subscriptionJpaRepository
                .findDetailedByChatIdAndLinkUrl(chatId, url.toString())
                .map(this::toTrackedLink);
    }

    @Override
    public Optional<TrackedLink> findTrackedLinkByChatIdAndLinkId(long chatId, long linkId) {
        return subscriptionJpaRepository
                .findDetailedByChatIdAndLinkId(chatId, linkId)
                .map(this::toTrackedLink);
    }

    @Override
    public void replaceTagIds(long subscriptionId, List<Long> tagIds) {
        SubscriptionEntity subscription = subscriptionJpaRepository
                .findById(subscriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Subscription not found: " + subscriptionId));

        LinkedHashSet<TagEntity> tags = new LinkedHashSet<>();
        if (tagIds != null) {
            for (Long tagId : tagIds) {
                tags.add(entityManager.getReference(TagEntity.class, tagId));
            }
        }

        subscription.setTags(tags);
        subscriptionJpaRepository.save(subscription);
    }

    @Override
    public void replaceFilterIds(long subscriptionId, List<Long> filterIds) {
        SubscriptionEntity subscription = subscriptionJpaRepository
                .findById(subscriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Subscription not found: " + subscriptionId));

        LinkedHashSet<FilterEntity> filters = new LinkedHashSet<>();
        if (filterIds != null) {
            for (Long filterId : filterIds) {
                filters.add(entityManager.getReference(FilterEntity.class, filterId));
            }
        }

        subscription.setFilters(filters);
        subscriptionJpaRepository.save(subscription);
    }

    private TrackedLink toTrackedLink(SubscriptionEntity subscription) {
        return new TrackedLink(
                subscription.getLink().getId(),
                URI.create(subscription.getLink().getUrl()),
                subscription.getTags().stream().map(TagEntity::getName).toList(),
                subscription.getFilters().stream().map(FilterEntity::getName).toList());
    }
}
