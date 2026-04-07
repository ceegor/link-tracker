package backend.academy.linktracker.scrapper.infrastructure.repository.orm;

import backend.academy.linktracker.scrapper.domain.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.InvalidTagAssignmentException;
import backend.academy.linktracker.scrapper.domain.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.scrapper.domain.exception.LinkNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.TagAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.TagNotFoundException;
import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.model.Tag;
import backend.academy.linktracker.scrapper.domain.model.TrackedLink;
import backend.academy.linktracker.scrapper.domain.repository.ScrapperRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.ChatEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.FilterEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.LinkEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.SubscriptionEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.TagEntity;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.ChatJpaRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.FilterJpaRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.LinkJpaRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.SubscriptionJpaRepository;
import backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa.TagJpaRepository;
import backend.academy.linktracker.scrapper.util.RepositorySanitizers;
import backend.academy.linktracker.scrapper.util.UriNormalizer;
import jakarta.persistence.EntityManager;
import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "ORM")
public class OrmScrapperRepository implements ScrapperRepository {

    private final ChatJpaRepository chatJpaRepository;
    private final LinkJpaRepository linkJpaRepository;
    private final SubscriptionJpaRepository subscriptionJpaRepository;
    private final TagJpaRepository tagJpaRepository;
    private final FilterJpaRepository filterJpaRepository;
    private final EntityManager entityManager;

    public OrmScrapperRepository(
            ChatJpaRepository chatJpaRepository,
            LinkJpaRepository linkJpaRepository,
            SubscriptionJpaRepository subscriptionJpaRepository,
            TagJpaRepository tagJpaRepository,
            FilterJpaRepository filterJpaRepository,
            EntityManager entityManager) {
        this.chatJpaRepository = chatJpaRepository;
        this.linkJpaRepository = linkJpaRepository;
        this.subscriptionJpaRepository = subscriptionJpaRepository;
        this.tagJpaRepository = tagJpaRepository;
        this.filterJpaRepository = filterJpaRepository;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void registerChat(long chatId) {
        if (chatJpaRepository.existsById(chatId)) {
            throw new ChatAlreadyExistsException(chatId);
        }

        chatJpaRepository.save(new ChatEntity(chatId));
    }

    @Override
    @Transactional
    public void deleteChat(long chatId) {
        ChatEntity chat = chatJpaRepository.findById(chatId).orElseThrow(() -> new ChatNotFoundException(chatId));
        chatJpaRepository.delete(chat);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrackedLink> getLinks(long chatId) {
        ensureChatExists(chatId);

        return subscriptionJpaRepository.findAllDetailedByChatId(chatId).stream()
                .map(this::toTrackedLink)
                .toList();
    }

    @Override
    @Transactional
    public TrackedLink addLink(long chatId, URI link, List<String> tags, List<String> filters) {
        ChatEntity chat = chatJpaRepository.findById(chatId).orElseThrow(() -> new ChatNotFoundException(chatId));

        URI normalized = UriNormalizer.normalize(link);
        String normalizedUrl = normalized.toString();

        LinkEntity linkEntity = linkJpaRepository
                .findByUrl(normalizedUrl)
                .orElseGet(() -> linkJpaRepository.save(new LinkEntity(normalizedUrl)));

        if (subscriptionJpaRepository.existsByChatIdAndLinkId(chatId, linkEntity.getId())) {
            throw new LinkAlreadyTrackedException(chatId, normalized);
        }

        SubscriptionEntity subscription = new SubscriptionEntity(chat, linkEntity);
        subscription.setTags(resolveTags(chat, tags));
        subscription.setFilters(resolveFilters(filters));

        SubscriptionEntity saved = subscriptionJpaRepository.save(subscription);

        return toTrackedLink(saved);
    }

    @Override
    @Transactional
    public TrackedLink removeLink(long chatId, URI link) {
        ensureChatExists(chatId);

        URI normalized = UriNormalizer.normalize(link);
        String normalizedUrl = normalized.toString();

        SubscriptionEntity subscription = subscriptionJpaRepository
                .findDetailedByChatIdAndLinkUrl(chatId, normalizedUrl)
                .orElseThrow(() -> new LinkNotFoundException(chatId, normalized));

        TrackedLink trackedLink = toTrackedLink(subscription);
        Long linkId = subscription.getLink().getId();

        subscriptionJpaRepository.delete(subscription);
        subscriptionJpaRepository.flush();

        if (subscriptionJpaRepository.countByLinkId(linkId) == 0) {
            linkJpaRepository.deleteById(linkId);
        }

        return trackedLink;
    }

    @Override
    @Transactional(readOnly = true)
    public Collection<MonitoredLink> findAllMonitoredLinks() {
        return subscriptionJpaRepository.findAllDetailed().stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        subscription -> subscription.getLink().getId(), java.util.stream.Collectors.toList()))
                .values()
                .stream()
                .map(subscriptions -> {
                    SubscriptionEntity first = subscriptions.getFirst();
                    LinkEntity link = first.getLink();

                    List<Long> chatIds = subscriptions.stream()
                            .map(subscription -> subscription.getChat().getId())
                            .sorted()
                            .toList();

                    return new MonitoredLink(
                            link.getId(), URI.create(link.getUrl()), chatIds, toInstant(link.getLastUpdatedAt()));
                })
                .sorted(Comparator.comparingLong(MonitoredLink::id))
                .toList();
    }

    @Override
    @Transactional
    public void updateLastUpdated(long linkId, Instant lastUpdated) {
        LinkEntity link = linkJpaRepository
                .findById(linkId)
                .orElseThrow(() -> new IllegalArgumentException("Link not found: " + linkId));

        link.setLastUpdatedAt(toOffsetDateTime(lastUpdated));
        linkJpaRepository.save(link);
    }

    @Override
    @Transactional
    public void clear() {
        entityManager.createNativeQuery("""
        truncate table subscription_filters,
                       subscription_tags,
                       subscriptions,
                       filters,
                       tags,
                       links,
                       chats
        restart identity cascade
        """).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Tag> getTags(long chatId) {
        ensureChatExists(chatId);

        return tagJpaRepository.findAllByChatIdOrderById(chatId).stream()
                .map(tag -> new Tag(tag.getId(), tag.getName()))
                .toList();
    }

    @Override
    @Transactional
    public Tag createTag(long chatId, String name) {
        ChatEntity chat = chatJpaRepository.findById(chatId).orElseThrow(() -> new ChatNotFoundException(chatId));
        String safeName = RepositorySanitizers.sanitizeName(name);

        if (tagJpaRepository.existsByChatIdAndName(chatId, safeName)) {
            throw new TagAlreadyExistsException(chatId, safeName);
        }

        TagEntity saved = tagJpaRepository.save(new TagEntity(chat, safeName));
        return new Tag(saved.getId(), saved.getName());
    }

    @Override
    @Transactional
    public Tag renameTag(long chatId, long tagId, String newName) {
        ensureChatExists(chatId);
        String safeName = RepositorySanitizers.sanitizeName(newName);

        TagEntity tag = tagJpaRepository
                .findByIdAndChatId(tagId, chatId)
                .orElseThrow(() -> new TagNotFoundException(chatId, tagId));

        if (!tag.getName().equals(safeName) && tagJpaRepository.existsByChatIdAndName(chatId, safeName)) {
            throw new TagAlreadyExistsException(chatId, safeName);
        }

        tag.setName(safeName);

        try {
            TagEntity saved = tagJpaRepository.save(tag);
            return new Tag(saved.getId(), saved.getName());
        } catch (DataIntegrityViolationException e) {
            throw new TagAlreadyExistsException(chatId, safeName);
        }
    }

    @Override
    @Transactional
    public void deleteTag(long chatId, long tagId) {
        ensureChatExists(chatId);

        TagEntity tag = tagJpaRepository
                .findByIdAndChatId(tagId, chatId)
                .orElseThrow(() -> new TagNotFoundException(chatId, tagId));

        tagJpaRepository.delete(tag);
    }

    @Override
    @Transactional
    public TrackedLink replaceTags(long chatId, long linkId, List<Long> tagIds) {
        ensureChatExists(chatId);

        SubscriptionEntity subscription = subscriptionJpaRepository
                .findDetailedByChatIdAndLinkId(chatId, linkId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Subscription not found for chatId=" + chatId + ", linkId=" + linkId));

        List<Long> safeTagIds = RepositorySanitizers.sanitizeIds(tagIds);
        List<TagEntity> tags =
                safeTagIds.isEmpty() ? List.of() : tagJpaRepository.findAllByChatIdAndIdIn(chatId, safeTagIds);

        if (tags.size() != safeTagIds.size()) {
            throw new InvalidTagAssignmentException(chatId, safeTagIds);
        }

        subscription.setTags(new LinkedHashSet<>(tags));
        SubscriptionEntity saved = subscriptionJpaRepository.save(subscription);

        return toTrackedLink(saved);
    }

    private void ensureChatExists(long chatId) {
        if (!chatJpaRepository.existsById(chatId)) {
            throw new ChatNotFoundException(chatId);
        }
    }

    private TrackedLink toTrackedLink(SubscriptionEntity subscription) {
        return new TrackedLink(
                subscription.getLink().getId(),
                URI.create(subscription.getLink().getUrl()),
                subscription.getTags().stream().map(TagEntity::getName).toList(),
                subscription.getFilters().stream().map(FilterEntity::getName).toList());
    }

    private Set<TagEntity> resolveTags(ChatEntity chat, List<String> tags) {
        List<String> safeTags = sanitizeNames(tags);
        if (safeTags.isEmpty()) {
            return Set.of();
        }

        long chatId = chat.getId();
        List<TagEntity> existing = tagJpaRepository.findAllByChatIdAndNameIn(chatId, safeTags);
        Set<String> existingNames =
                existing.stream().map(TagEntity::getName).collect(java.util.stream.Collectors.toSet());

        List<TagEntity> created = safeTags.stream()
                .filter(name -> !existingNames.contains(name))
                .map(name -> new TagEntity(chat, name))
                .map(tagJpaRepository::save)
                .toList();

        Set<TagEntity> result = new LinkedHashSet<>();
        result.addAll(existing);
        result.addAll(created);
        return result;
    }

    private Set<FilterEntity> resolveFilters(List<String> filters) {
        List<String> safeFilters = sanitizeNames(filters);
        if (safeFilters.isEmpty()) {
            return Set.of();
        }

        List<FilterEntity> existing = filterJpaRepository.findByNameIn(safeFilters);
        Set<String> existingNames =
                existing.stream().map(FilterEntity::getName).collect(java.util.stream.Collectors.toSet());

        List<FilterEntity> created = safeFilters.stream()
                .filter(name -> !existingNames.contains(name))
                .map(FilterEntity::new)
                .map(filterJpaRepository::save)
                .toList();

        Set<FilterEntity> result = new LinkedHashSet<>();
        result.addAll(existing);
        result.addAll(created);
        return result;
    }

    private static List<String> sanitizeNames(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        return values.stream()
                .filter(val -> val != null && !val.isBlank())
                .map(String::trim)
                .collect(java.util.stream.Collectors.collectingAndThen(
                        java.util.stream.Collectors.toCollection(LinkedHashSet::new), List::copyOf));
    }

    private static OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    private static Instant toInstant(OffsetDateTime dateTime) {
        return dateTime == null ? null : dateTime.toInstant();
    }
}
