package backend.academy.linktracker.scrapper.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.bot.BotClient;
import backend.academy.linktracker.scrapper.bot.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.checker.CompositeLinkChecker;
import backend.academy.linktracker.scrapper.checker.DetectedLinkUpdate;
import backend.academy.linktracker.scrapper.checker.LinkCheckResult;
import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class LinkUpdateProcessingServiceTest {

    private LinkMonitoringService linkMonitoringService;
    private CompositeLinkChecker checker;
    private BotClient botClient;
    private LinkUpdateProcessingService service;

    @BeforeEach
    void setUp() {
        linkMonitoringService = mock(LinkMonitoringService.class);
        checker = mock(CompositeLinkChecker.class);
        botClient = mock(BotClient.class);

        service = new LinkUpdateProcessingService(linkMonitoringService, checker, botClient);
    }

    @Test
    void firstProcessing_onlyStoresBaseline_andDoesNotSendNotification() {
        MonitoredLink link = new MonitoredLink(10L, URI.create("https://github.com/user/repo"), List.of(1L), null);

        Instant fetched = Instant.parse("2026-03-09T10:15:30Z");

        when(checker.check(link.url(), null)).thenReturn(new LinkCheckResult(fetched, List.of()));

        int sent = service.process(link);

        assertThat(sent).isZero();
        verify(linkMonitoringService).updateLastUpdated(10L, fetched);
        verifyNoInteractions(botClient);
    }

    @Test
    void process_sendsNotificationsForDetectedUpdates() {
        MonitoredLink link = new MonitoredLink(
                10L,
                URI.create("https://github.com/user/repo"),
                List.of(1L, 2L),
                Instant.parse("2026-03-09T09:00:00Z"));

        DetectedLinkUpdate first = new DetectedLinkUpdate(
                "Новый Issue", "Bug report", "alice", Instant.parse("2026-03-09T10:00:00Z"), "Issue body");

        DetectedLinkUpdate second = new DetectedLinkUpdate(
                "Новый PR", "Add feature", "bob", Instant.parse("2026-03-09T11:00:00Z"), "PR body");

        Instant newest = Instant.parse("2026-03-09T11:00:00Z");

        when(checker.check(link.url(), link.lastUpdated()))
                .thenReturn(new LinkCheckResult(newest, List.of(first, second)));

        int sent = service.process(link);

        assertThat(sent).isEqualTo(2);

        ArgumentCaptor<LinkUpdate> captor = ArgumentCaptor.forClass(LinkUpdate.class);
        verify(botClient, times(2)).sendUpdate(captor.capture());

        List<LinkUpdate> updates = captor.getAllValues();
        assertThat(updates).hasSize(2);
        assertThat(updates.get(0).url()).isEqualTo(link.url());
        assertThat(updates.get(0).tgChatIds()).containsExactly(1L, 2L);
        assertThat(updates.get(0).description()).contains("Новый Issue");
        assertThat(updates.get(0).description()).contains("Bug report");
        assertThat(updates.get(0).description()).contains("alice");

        assertThat(updates.get(1).description()).contains("Новый PR");
        assertThat(updates.get(1).description()).contains("Add feature");
        assertThat(updates.get(1).description()).contains("bob");

        verify(linkMonitoringService).updateLastUpdated(10L, newest);
    }

    @Test
    void process_updatesTimestampWhenNoNewEventsButSourceHasNewerTimestamp() {
        MonitoredLink link = new MonitoredLink(
                10L, URI.create("https://github.com/user/repo"), List.of(1L), Instant.parse("2026-03-09T09:00:00Z"));

        Instant newerTimestamp = Instant.parse("2026-03-09T10:00:00Z");

        when(checker.check(link.url(), link.lastUpdated())).thenReturn(new LinkCheckResult(newerTimestamp, List.of()));

        int sent = service.process(link);

        assertThat(sent).isZero();
        verifyNoInteractions(botClient);
        verify(linkMonitoringService).updateLastUpdated(10L, newerTimestamp);
    }

    @Test
    void process_doesNothingWhenNoUpdatesAndTimestampDidNotAdvance() {
        Instant lastSeen = Instant.parse("2026-03-09T09:00:00Z");

        MonitoredLink link = new MonitoredLink(10L, URI.create("https://github.com/user/repo"), List.of(1L), lastSeen);

        when(checker.check(link.url(), link.lastUpdated())).thenReturn(new LinkCheckResult(lastSeen, List.of()));

        int sent = service.process(link);

        assertThat(sent).isZero();
        verifyNoInteractions(botClient);
        verify(linkMonitoringService, never()).updateLastUpdated(anyLong(), any());
    }

    @Test
    void process_truncatesPreviewTo200Chars() {
        MonitoredLink link = new MonitoredLink(
                10L, URI.create("https://github.com/user/repo"), List.of(1L), Instant.parse("2026-03-09T09:00:00Z"));

        String longPreview = "x".repeat(250);

        DetectedLinkUpdate update = new DetectedLinkUpdate(
                "Новый Issue", "Bug report", "alice", Instant.parse("2026-03-09T10:00:00Z"), longPreview);

        when(checker.check(link.url(), link.lastUpdated()))
                .thenReturn(new LinkCheckResult(Instant.parse("2026-03-09T10:00:00Z"), List.of(update)));

        service.process(link);

        ArgumentCaptor<LinkUpdate> captor = ArgumentCaptor.forClass(LinkUpdate.class);
        verify(botClient).sendUpdate(captor.capture());

        assertThat(captor.getValue().description()).contains("x".repeat(200));
        assertThat(captor.getValue().description()).doesNotContain("x".repeat(201));
    }
}
