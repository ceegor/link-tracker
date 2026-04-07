package backend.academy.linktracker.scrapper.infrastructure.repository.orm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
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
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(
        properties = {
            "app.access-type=ORM",
            "app.scheduler.enabled=false",
            "spring.jpa.hibernate.ddl-auto=none",
            "spring.liquibase.change-log=file:../migrations/master.xml"
        })
@Import(TestcontainersConfiguration.class)
public class OrmScrapperRepositoryIntegrationTest {

    @Autowired
    private ScrapperRepository repo;

    @Autowired
    private JdbcTemplate jdbcTemplate;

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
    void registerChat_savesChat() {
        repo.registerChat(1L);

        Integer count = jdbcTemplate.queryForObject("select count(*) from chats where id = 1", Integer.class);

        assertThat(count).isEqualTo(1);
    }

    @Test
    void registerSameChatTwice_throwsException() {
        repo.registerChat(1L);

        assertThatThrownBy(() -> repo.registerChat(1L)).isInstanceOf(ChatAlreadyExistsException.class);
    }

    @Test
    void getLinks_forUnknownChat_throwsException() {
        assertThatThrownBy(() -> repo.getLinks(999L)).isInstanceOf(ChatNotFoundException.class);
    }

    @Test
    void addLink_savesLinkWithTagsAndFilters() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(chatId);

        TrackedLink saved = repo.addLink(chatId, url, List.of("work", "java"), List.of("unread"));

        assertThat(saved.url()).isEqualTo(url);
        assertThat(saved.tags()).containsExactlyInAnyOrder("work", "java");
        assertThat(saved.filters()).containsExactly("unread");

        List<TrackedLink> links = repo.getLinks(chatId);
        assertThat(links).hasSize(1);
        assertThat(links.getFirst().url()).isEqualTo(url);
        assertThat(links.getFirst().tags()).containsExactlyInAnyOrder("work", "java");
        assertThat(links.getFirst().filters()).containsExactly("unread");
    }

    @Test
    void addDuplicateLink_throwsException() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(chatId);
        repo.addLink(chatId, url, List.of("work"), List.of());

        assertThatThrownBy(() -> repo.addLink(chatId, url, List.of("work"), List.of()))
                .isInstanceOf(LinkAlreadyTrackedException.class);
    }

    @Test
    void addLink_toUnknownChat_throwsException() {
        URI url = URI.create("https://github.com/user/repo");

        assertThatThrownBy(() -> repo.addLink(999L, url, List.of("work"), List.of()))
                .isInstanceOf(ChatNotFoundException.class);
    }

    @Test
    void deleteChat_removesChat() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(chatId);
        repo.addLink(chatId, url, List.of("work"), List.of());

        repo.deleteChat(chatId);

        assertThatThrownBy(() -> repo.getLinks(chatId)).isInstanceOf(ChatNotFoundException.class);

        Integer chatCount = jdbcTemplate.queryForObject("select count(*) from chats where id = 1", Integer.class);
        assertThat(chatCount).isZero();
    }

    @Test
    void removeLink_removesSavedLink() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(chatId);
        repo.addLink(chatId, url, List.of("work"), List.of("unread"));

        TrackedLink removed = repo.removeLink(chatId, url);

        assertThat(removed.url()).isEqualTo(url);
        assertThat(removed.tags()).containsExactly("work");
        assertThat(removed.filters()).containsExactly("unread");
        assertThat(repo.getLinks(chatId)).isEmpty();
    }

    @Test
    void removeUnknownLink_throwsException() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(chatId);

        assertThatThrownBy(() -> repo.removeLink(chatId, url)).isInstanceOf(LinkNotFoundException.class);
    }

    @Test
    void findAllMonitoredLinks_returnsWatchers() {
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(1L);
        repo.registerChat(2L);

        repo.addLink(1L, url, List.of("work"), List.of());
        repo.addLink(2L, url, List.of("study"), List.of());

        List<MonitoredLink> links = List.copyOf(repo.findAllMonitoredLinks());

        assertThat(links).hasSize(1);
        assertThat(links.getFirst().url()).isEqualTo(url);
        assertThat(links.getFirst().chatIds()).containsExactlyInAnyOrder(1L, 2L);
        assertThat(links.getFirst().lastUpdated()).isNull();
    }

    @Test
    void updateLastUpdated_updatesTimestamp() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");
        Instant timestamp = Instant.parse("2025-03-09T10:00:00Z");

        repo.registerChat(chatId);
        TrackedLink saved = repo.addLink(chatId, url, List.of(), List.of());

        repo.updateLastUpdated(saved.id(), timestamp);

        List<MonitoredLink> links = List.copyOf(repo.findAllMonitoredLinks());
        assertThat(links).hasSize(1);
        assertThat(links.getFirst().lastUpdated()).isEqualTo(timestamp);
    }

    @Test
    void createTag_savesTagForChat() {
        repo.registerChat(1L);

        Tag tag = repo.createTag(1L, "work");

        assertThat(tag.name()).isEqualTo("work");

        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from tags where chat_id = ? and name = ?", Integer.class, 1L, "work");

        assertThat(count).isEqualTo(1);
    }

    @Test
    void createSameTagNameInDifferentChats_savesBoth() {
        repo.registerChat(1L);
        repo.registerChat(2L);

        Tag tag1 = repo.createTag(1L, "work");
        Tag tag2 = repo.createTag(2L, "work");

        assertThat(tag1.name()).isEqualTo("work");
        assertThat(tag2.name()).isEqualTo("work");
        assertThat(tag1.id()).isNotEqualTo(tag2.id());

        Integer count = jdbcTemplate.queryForObject("select count(*) from tags where name = ?", Integer.class, "work");

        assertThat(count).isEqualTo(2);
    }

    @Test
    void createDuplicateTagInSameChat_throwsException() {
        repo.registerChat(1L);
        repo.createTag(1L, "work");

        assertThatThrownBy(() -> repo.createTag(1L, "work")).isInstanceOf(TagAlreadyExistsException.class);
    }

    @Test
    void getTags_returnsOnlyChatTags() {
        repo.registerChat(1L);
        repo.registerChat(2L);

        repo.createTag(1L, "work");
        repo.createTag(1L, "java");
        repo.createTag(2L, "other");

        List<Tag> tags = repo.getTags(1L);

        assertThat(tags).hasSize(2);
        assertThat(tags).extracting(Tag::name).containsExactly("work", "java");
    }

    @Test
    void renameTag_updatesName() {
        repo.registerChat(1L);
        Tag created = repo.createTag(1L, "work");

        Tag updated = repo.renameTag(1L, created.id(), "job");

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.name()).isEqualTo("job");

        String name = jdbcTemplate.queryForObject("select name from tags where id = ?", String.class, created.id());

        assertThat(name).isEqualTo("job");
    }

    @Test
    void renameTag_toExistingNameInSameChat_throwsException() {
        repo.registerChat(1L);
        Tag work = repo.createTag(1L, "work");
        repo.createTag(1L, "java");

        assertThatThrownBy(() -> repo.renameTag(1L, work.id(), "java")).isInstanceOf(TagAlreadyExistsException.class);
    }

    @Test
    void deleteTag_removesOnlyRequestedTag() {
        repo.registerChat(1L);
        Tag work = repo.createTag(1L, "work");
        repo.createTag(1L, "java");

        repo.deleteTag(1L, work.id());

        List<Tag> tags = repo.getTags(1L);

        assertThat(tags).hasSize(1);
        assertThat(tags.getFirst().name()).isEqualTo("java");
    }

    @Test
    void deleteMissingTag_throwsException() {
        repo.registerChat(1L);

        assertThatThrownBy(() -> repo.deleteTag(1L, 999L)).isInstanceOf(TagNotFoundException.class);
    }

    @Test
    void replaceTags_updatesSubscriptionTags() {
        repo.registerChat(1L);

        Tag work = repo.createTag(1L, "work");
        Tag java = repo.createTag(1L, "java");

        TrackedLink saved = repo.addLink(1L, URI.create("https://github.com/user/repo"), List.of("work"), List.of());

        TrackedLink updated = repo.replaceTags(1L, saved.id(), List.of(java.id()));

        assertThat(updated.tags()).containsExactly("java");

        List<TrackedLink> links = repo.getLinks(1L);
        assertThat(links).hasSize(1);
        assertThat(links.getFirst().tags()).containsExactly("java");
    }

    @Test
    void replaceTags_withForeignChatTag_throwsException() {
        repo.registerChat(1L);
        repo.registerChat(2L);

        Tag foreign = repo.createTag(2L, "foreign");
        TrackedLink saved = repo.addLink(1L, URI.create("https://github.com/user/repo"), List.of(), List.of());

        assertThatThrownBy(() -> repo.replaceTags(1L, saved.id(), List.of(foreign.id())))
                .isInstanceOf(InvalidTagAssignmentException.class);
    }

    @Test
    void deleteTag_doesNotAffectSameNamedTagInAnotherChat() {
        repo.registerChat(1L);
        repo.registerChat(2L);

        Tag tag1 = repo.createTag(1L, "work");
        repo.createTag(2L, "work");

        repo.deleteTag(1L, tag1.id());

        List<Tag> chat1Tags = repo.getTags(1L);
        List<Tag> chat2Tags = repo.getTags(2L);

        assertThat(chat1Tags).isEmpty();
        assertThat(chat2Tags).hasSize(1);
        assertThat(chat2Tags.getFirst().name()).isEqualTo("work");
    }
}
