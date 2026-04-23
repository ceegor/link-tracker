package backend.academy.linktracker.scrapper.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.model.Tag;
import backend.academy.linktracker.scrapper.domain.model.TrackedLink;
import backend.academy.linktracker.scrapper.domain.repository.ChatRepository;
import backend.academy.linktracker.scrapper.domain.repository.FilterRepository;
import backend.academy.linktracker.scrapper.domain.repository.LinkRepository;
import backend.academy.linktracker.scrapper.domain.repository.SubscriptionRepository;
import backend.academy.linktracker.scrapper.domain.repository.TagRepository;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

public abstract class AbstractRepositoryIntegrationTest {

    @Autowired
    protected ChatRepository chatRepository;

    @Autowired
    protected LinkRepository linkRepository;

    @Autowired
    protected SubscriptionRepository subscriptionRepository;

    @Autowired
    protected TagRepository tagRepository;

    @Autowired
    protected FilterRepository filterRepository;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetState() {
        jdbcTemplate.execute("""
            truncate table subscription_filters,
                           subscription_tags,
                           subscriptions,
                           filters,
                           tags,
                           links,
                           chats
            restart identity cascade
            """);
    }

    @Test
    void chatRepository_savesAndDeletesChat() {
        assertThat(chatRepository.existsById(1L)).isFalse();

        chatRepository.save(1L);

        assertThat(chatRepository.existsById(1L)).isTrue();

        chatRepository.deleteById(1L);

        assertThat(chatRepository.existsById(1L)).isFalse();
    }

    @Test
    void tagRepository_crudIsScopedByChat() {
        chatRepository.save(1L);
        chatRepository.save(2L);

        Tag tag1 = tagRepository.save(1L, "work");
        Tag tag2 = tagRepository.save(2L, "work");

        assertThat(tag1.id()).isNotEqualTo(tag2.id());
        assertThat(tagRepository.findAllByChatId(1L)).extracting(Tag::name).containsExactly("work");
        assertThat(tagRepository.findAllByChatId(2L)).extracting(Tag::name).containsExactly("work");

        Tag updated = tagRepository.updateName(1L, tag1.id(), "job").orElseThrow();

        assertThat(updated.name()).isEqualTo("job");
        assertThat(tagRepository.findByChatIdAndName(1L, "job")).isPresent();
        assertThat(tagRepository.findByChatIdAndName(1L, "work")).isEmpty();
        assertThat(tagRepository.findByChatIdAndName(2L, "work")).isPresent();

        assertThat(tagRepository.deleteByIdAndChatId(tag1.id(), 1L)).isTrue();
        assertThat(tagRepository.findAllByChatId(1L)).isEmpty();
        assertThat(tagRepository.findAllByChatId(2L)).extracting(Tag::name).containsExactly("work");
    }

    @Test
    void subscriptionRepository_returnsTrackedLinksWithTagsAndFilters() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        chatRepository.save(chatId);

        long linkId = ensureLinkId(url);
        long subscriptionId = subscriptionRepository.save(chatId, linkId);

        subscriptionRepository.replaceTagIds(subscriptionId, resolveTagIds(chatId, List.of("work", "java")));
        subscriptionRepository.replaceFilterIds(subscriptionId, resolveFilterIds(List.of("unread")));

        List<TrackedLink> links = subscriptionRepository.findTrackedLinksByChatId(chatId);

        assertThat(links).hasSize(1);
        assertThat(links.getFirst().id()).isEqualTo(linkId);
        assertThat(links.getFirst().url()).isEqualTo(url);
        assertThat(links.getFirst().tags()).containsExactlyInAnyOrder("work", "java");
        assertThat(links.getFirst().filters()).containsExactly("unread");

        assertThat(subscriptionRepository.findTrackedLinkByChatIdAndUrl(chatId, url))
                .isPresent();
        assertThat(subscriptionRepository.findTrackedLinkByChatIdAndLinkId(chatId, linkId))
                .isPresent();
        assertThat(subscriptionRepository.findSubscriptionIdByChatIdAndLinkId(chatId, linkId))
                .contains(subscriptionId);
    }

    @Test
    void linkRepository_returnsMonitoredLinksAndUpdatesTimestamp() {
        URI url = URI.create("https://github.com/user/repo");
        Instant timestamp = Instant.parse("2025-03-09T10:00:00Z");

        chatRepository.save(1L);
        chatRepository.save(2L);

        long linkId = ensureLinkId(url);
        long sub1 = subscriptionRepository.save(1L, linkId);
        long sub2 = subscriptionRepository.save(2L, linkId);

        subscriptionRepository.replaceTagIds(sub1, resolveTagIds(1L, List.of("work")));
        subscriptionRepository.replaceTagIds(sub2, resolveTagIds(2L, List.of("study")));

        assertThat(linkRepository.updateLastUpdated(linkId, timestamp)).isTrue();

        List<MonitoredLink> links = List.copyOf(linkRepository.findAllMonitoredLinks());

        assertThat(links).hasSize(1);
        assertThat(links.getFirst().id()).isEqualTo(linkId);
        assertThat(links.getFirst().url()).isEqualTo(url);
        assertThat(links.getFirst().chatIds()).containsExactlyInAnyOrder(1L, 2L);
        assertThat(links.getFirst().lastUpdated()).isEqualTo(timestamp);
    }

    @Test
    void linkRepository_returnsBatchesOrderedByLinkId() {
        chatRepository.save(1L);

        URI firstUrl = URI.create("https://github.com/user/repo-1");
        URI secondUrl = URI.create("https://github.com/user/repo-2");

        long firstLinkId = ensureLinkId(firstUrl);
        long secondLinkId = ensureLinkId(secondUrl);

        subscriptionRepository.save(1L, firstLinkId);
        subscriptionRepository.save(1L, secondLinkId);

        List<MonitoredLink> firstBatch = linkRepository.findMonitoredLinksBatch(0L, 1);

        assertThat(firstBatch).hasSize(1);
        assertThat(firstBatch.getFirst().id()).isEqualTo(firstLinkId);

        List<MonitoredLink> secondBatch =
                linkRepository.findMonitoredLinksBatch(firstBatch.getFirst().id(), 1);

        assertThat(secondBatch).hasSize(1);
        assertThat(secondBatch.getFirst().id()).isEqualTo(secondLinkId);
    }

    @Test
    void subscriptionRepository_deletesSubscriptionsAndCountsWatchers() {
        URI url = URI.create("https://github.com/user/repo");

        chatRepository.save(1L);
        chatRepository.save(2L);

        long linkId = ensureLinkId(url);
        long sub1 = subscriptionRepository.save(1L, linkId);
        long sub2 = subscriptionRepository.save(2L, linkId);

        assertThat(subscriptionRepository.countByLinkId(linkId)).isEqualTo(2);

        assertThat(subscriptionRepository.deleteById(sub1)).isTrue();
        assertThat(subscriptionRepository.countByLinkId(linkId)).isEqualTo(1);

        assertThat(subscriptionRepository.deleteById(sub2)).isTrue();
        assertThat(subscriptionRepository.countByLinkId(linkId)).isZero();
    }

    private long ensureLinkId(URI url) {
        return linkRepository.findIdByUrl(url).orElseGet(() -> linkRepository.save(url));
    }

    private List<Long> resolveTagIds(long chatId, List<String> names) {
        return names.stream()
                .map(name -> tagRepository
                        .findByChatIdAndName(chatId, name)
                        .map(Tag::id)
                        .orElseGet(() -> tagRepository.save(chatId, name).id()))
                .toList();
    }

    private List<Long> resolveFilterIds(List<String> names) {
        return names.stream()
                .map(name -> filterRepository.findIdByName(name).orElseGet(() -> filterRepository.save(name)))
                .toList();
    }
}
