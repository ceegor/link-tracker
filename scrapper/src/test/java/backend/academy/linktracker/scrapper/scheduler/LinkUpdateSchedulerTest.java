package backend.academy.linktracker.scrapper.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.bot.BotClient;
import backend.academy.linktracker.scrapper.bot.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.checker.CompositeLinkChecker;
import backend.academy.linktracker.scrapper.domain.repository.InMemoryScrapperRepository;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class LinkUpdateSchedulerTest {

    private InMemoryScrapperRepository repo;
    private CompositeLinkChecker checker;
    private BotClient botClient;
    private SchedulerProperties properties;
    private LinkUpdateScheduler scheduler;

    @BeforeEach
    void setUp() {
        repo = new InMemoryScrapperRepository();
        checker = mock(CompositeLinkChecker.class);
        botClient = mock(BotClient.class);

        properties = new SchedulerProperties();
        properties.setEnabled(true);
        properties.setInterval(Duration.ofSeconds(1));

        scheduler = new LinkUpdateScheduler(properties, repo, checker, botClient);
    }

    @Test
    void firstTick_onlyStoresLastUpdated_andDoesNotSendNotification() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(chatId);
        repo.addLink(chatId, url, List.of("work"), List.of());

        when(checker.fetchLastUpdated(eq(url)))
        .thenReturn(Instant.parse("2025-03-09T10:00:00Z"));

        scheduler.tick();

        verify(botClient, never()).sendUpdate(any());

        var globalLink = repo.allGlobalLinks().iterator().next();
        assertThat(globalLink.lastUpdated()).isEqualTo(Instant.parse("2025-03-09T10:00:00Z"));
    }

    @Test
    void secondTick_withNewerTimestamp_sendsNotification() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(chatId);
        repo.addLink(chatId, url, List.of("work"), List.of());

        when(checker.fetchLastUpdated(eq(url)))
            .thenReturn(
                Instant.parse("2025-03-09T10:00:00Z"),
                Instant.parse("2025-03-09T11:00:00Z")
            );

        scheduler.tick();
        scheduler.tick();

        ArgumentCaptor<LinkUpdate> captor = ArgumentCaptor.forClass(LinkUpdate.class);
        verify(botClient, times(1)).sendUpdate(captor.capture());

        LinkUpdate sent = captor.getValue();
        assertThat(sent.url()).isEqualTo(url);
        assertThat(sent.tgChatIds()).containsExactly(chatId);
        assertThat(sent.description()).contains("Обнаружено обновление");
    }

    @Test
    void notificationIsSentOnlyToWatchersOfThatLink() {
        long watcherChatId = 1L;
        long otherChatId = 2L;

        URI watchedUrl = URI.create("https://github.com/user/repo");
        URI otherUrl = URI.create("https://github.com/other/another-repo");

        repo.registerChat(watcherChatId);
        repo.registerChat(otherChatId);

        repo.addLink(watcherChatId, watchedUrl, List.of(), List.of());
        repo.addLink(otherChatId, otherUrl, List.of(), List.of());

        when(checker.fetchLastUpdated(eq(watchedUrl)))
        .thenReturn(
            Instant.parse("2025-03-09T10:00:00Z"),
            Instant.parse("2025-03-09T11:00:00Z")
        );

        when(checker.fetchLastUpdated(eq(otherUrl)))
            .thenReturn(
                Instant.parse("2025-03-09T10:00:00Z"),
                Instant.parse("2025-03-09T10:00:00Z")
            );

        scheduler.tick();
        scheduler.tick();

        ArgumentCaptor<LinkUpdate> captor = ArgumentCaptor.forClass(LinkUpdate.class);
        verify(botClient, times(1)).sendUpdate(captor.capture());

        LinkUpdate sent = captor.getValue();
        assertThat(sent.url()).isEqualTo(watchedUrl);
        assertThat(sent.tgChatIds()).containsExactly(watcherChatId);
        assertThat(sent.tgChatIds()).doesNotContain(otherChatId);
    }

    @Test
    void disableScheduler_doesNothing() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(chatId);
        repo.addLink(chatId, url, List.of(), List.of());

        properties.setEnabled(false);

        scheduler.tick();

        verifyNoInteractions(checker);
        verifyNoInteractions(botClient);
    }

    @Test
    void checkerFailure_doesNotCrashScheduler_andDoesNotSendNotification() {
        long chatId = 1L;
        URI url = URI.create("https://github.com/user/repo");

        repo.registerChat(chatId);
        repo.addLink(chatId, url, List.of(), List.of());

        when(checker.fetchLastUpdated(eq(url)))
            .thenThrow(new RuntimeException("GitHub 500"));

        scheduler.tick();

        verify(botClient, never()).sendUpdate(any());

        var globalLink = repo.allGlobalLinks().iterator().next();
        assertThat(globalLink.lastUpdated()).isNull();
    }


}
