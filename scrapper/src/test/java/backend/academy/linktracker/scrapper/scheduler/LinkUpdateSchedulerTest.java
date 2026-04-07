package backend.academy.linktracker.scrapper.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.bot.BotClient;
import backend.academy.linktracker.scrapper.bot.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.checker.CompositeLinkChecker;
import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.service.LinkMonitoringService;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class LinkUpdateSchedulerTest {

    private LinkMonitoringService linkMonitoringService;
    private CompositeLinkChecker checker;
    private BotClient botClient;
    private SchedulerProperties properties;
    private LinkUpdateScheduler scheduler;

    @BeforeEach
    void setUp() {
        linkMonitoringService = mock(LinkMonitoringService.class);
        checker = mock(CompositeLinkChecker.class);
        botClient = mock(BotClient.class);

        properties = new SchedulerProperties();
        properties.setEnabled(true);
        properties.setInterval(Duration.ofSeconds(1));

        scheduler = new LinkUpdateScheduler(properties, linkMonitoringService, checker, botClient);
    }

    @Test
    void firstTick_onlyStoresLastUpdated_andDoesNotSendNotification() {
        long chatId = 1L;
        long linkId = 10L;
        URI url = URI.create("https://github.com/user/repo");
        Instant fetched = Instant.parse("2025-03-09T10:00:00Z");

        when(linkMonitoringService.findAllMonitoredLinks())
                .thenReturn(List.of(new MonitoredLink(linkId, url, List.of(chatId), null)));

        when(checker.fetchLastUpdated(eq(url))).thenReturn(fetched);

        scheduler.tick();

        verify(botClient, never()).sendUpdate(any());
        verify(linkMonitoringService).updateLastUpdated(linkId, fetched);
    }

    @Test
    void secondTick_withNewerTimestamp_sendsNotification() {
        long chatId = 1L;
        long linkId = 10L;
        URI url = URI.create("https://github.com/user/repo");
        Instant first = Instant.parse("2025-03-09T10:00:00Z");
        Instant second = Instant.parse("2025-03-09T11:00:00Z");

        when(linkMonitoringService.findAllMonitoredLinks())
                .thenReturn(List.of(new MonitoredLink(linkId, url, List.of(chatId), null)))
                .thenReturn(List.of(new MonitoredLink(linkId, url, List.of(chatId), first)));

        when(checker.fetchLastUpdated(eq(url))).thenReturn(first, second);

        scheduler.tick();
        scheduler.tick();

        ArgumentCaptor<LinkUpdate> captor = ArgumentCaptor.forClass(LinkUpdate.class);
        verify(botClient, times(1)).sendUpdate(captor.capture());

        LinkUpdate sent = captor.getValue();
        assertThat(sent.url()).isEqualTo(url);
        assertThat(sent.tgChatIds()).containsExactly(chatId);
        assertThat(sent.description()).contains("Обнаружено обновление");

        verify(linkMonitoringService).updateLastUpdated(linkId, first);
        verify(linkMonitoringService).updateLastUpdated(linkId, second);
    }

    @Test
    void notificationIsSentOnlyToWatchersOfThatLink() {
        long watcherChatId = 1L;
        long otherChatId = 2L;

        long watchedLinkId = 10L;
        long otherLinkId = 20L;

        URI watchedUrl = URI.create("https://github.com/user/repo");
        URI otherUrl = URI.create("https://github.com/other/another-repo");

        Instant first = Instant.parse("2025-03-09T10:00:00Z");
        Instant second = Instant.parse("2025-03-09T11:00:00Z");

        when(linkMonitoringService.findAllMonitoredLinks())
                .thenReturn(List.of(
                        new MonitoredLink(watchedLinkId, watchedUrl, List.of(watcherChatId), null),
                        new MonitoredLink(otherLinkId, otherUrl, List.of(otherChatId), null)))
                .thenReturn(List.of(
                        new MonitoredLink(watchedLinkId, watchedUrl, List.of(watcherChatId), first),
                        new MonitoredLink(otherLinkId, otherUrl, List.of(otherChatId), first)));

        when(checker.fetchLastUpdated(eq(watchedUrl))).thenReturn(first, second);

        when(checker.fetchLastUpdated(eq(otherUrl))).thenReturn(first, first);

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
        properties.setEnabled(false);

        scheduler.tick();

        verifyNoInteractions(linkMonitoringService);
        verifyNoInteractions(checker);
        verifyNoInteractions(botClient);
    }

    @Test
    void checkerFailure_doesNotCrashScheduler_andDoesNotSendNotification() {
        long chatId = 1L;
        long linkId = 10L;
        URI url = URI.create("https://github.com/user/repo");

        when(linkMonitoringService.findAllMonitoredLinks())
                .thenReturn(List.of(new MonitoredLink(linkId, url, List.of(chatId), null)));

        when(checker.fetchLastUpdated(eq(url))).thenThrow(new RuntimeException("GitHub 500"));

        scheduler.tick();

        verify(botClient, never()).sendUpdate(any());
        verify(linkMonitoringService, never()).updateLastUpdated(anyLong(), any(Instant.class));
    }
}
