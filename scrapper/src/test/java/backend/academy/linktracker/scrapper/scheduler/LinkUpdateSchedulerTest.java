package backend.academy.linktracker.scrapper.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.bot.BotNotificationFactory;
import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.bot.dto.NotificationType;
import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.service.LinkMonitoringService;
import backend.academy.linktracker.scrapper.domain.service.LinkUpdateProcessingService;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class LinkUpdateSchedulerTest {

    private LinkMonitoringService linkMonitoringService;
    private LinkUpdateProcessingService processingService;
    private NotificationPublisher notificationPublisher;
    private BotNotificationFactory notificationFactory;
    private SchedulerProperties properties;
    private LinkUpdateScheduler scheduler;

    @BeforeEach
    void setUp() {
        linkMonitoringService = mock(LinkMonitoringService.class);
        processingService = mock(LinkUpdateProcessingService.class);
        notificationPublisher = mock(NotificationPublisher.class);
        notificationFactory = new BotNotificationFactory();

        properties = new SchedulerProperties();
        properties.setEnabled(true);
        properties.setInterval(Duration.ofSeconds(1));
        properties.setBatchSize(2);
        properties.setParallelism(4);

        Executor directExecutor = Runnable::run;

        scheduler = new LinkUpdateScheduler(
                properties,
                linkMonitoringService,
                processingService,
                notificationPublisher,
                notificationFactory,
                directExecutor);
    }

    @Test
    void tick_processesSingleBatch() {
        MonitoredLink first = new MonitoredLink(
                10L, URI.create("https://github.com/user/repo1"), List.of(1L), Instant.parse("2026-03-09T10:00:00Z"));

        MonitoredLink second = new MonitoredLink(
                20L, URI.create("https://github.com/user/repo2"), List.of(2L), Instant.parse("2026-03-09T11:00:00Z"));

        when(linkMonitoringService.findMonitoredLinksBatch(0L, 2)).thenReturn(List.of(first, second));
        when(linkMonitoringService.findMonitoredLinksBatch(20L, 2)).thenReturn(List.of());

        when(processingService.process(first)).thenReturn(1);
        when(processingService.process(second)).thenReturn(2);

        scheduler.tick();

        verify(linkMonitoringService).findMonitoredLinksBatch(0L, 2);
        verify(linkMonitoringService).findMonitoredLinksBatch(20L, 2);
        verify(processingService).process(first);
        verify(processingService).process(second);
        verifyNoInteractions(notificationPublisher);
    }

    @Test
    void tick_processesMultipleBatches() {
        MonitoredLink first = new MonitoredLink(
                10L, URI.create("https://github.com/user/repo1"), List.of(1L), Instant.parse("2026-03-09T10:00:00Z"));

        MonitoredLink second = new MonitoredLink(
                20L, URI.create("https://github.com/user/repo2"), List.of(2L), Instant.parse("2026-03-09T11:00:00Z"));

        MonitoredLink third = new MonitoredLink(
                30L,
                URI.create("https://stackoverflow.com/questions/123/test"),
                List.of(3L),
                Instant.parse("2026-03-09T12:00:00Z"));

        when(linkMonitoringService.findMonitoredLinksBatch(0L, 2)).thenReturn(List.of(first, second));
        when(linkMonitoringService.findMonitoredLinksBatch(20L, 2)).thenReturn(List.of(third));
        when(linkMonitoringService.findMonitoredLinksBatch(30L, 2)).thenReturn(List.of());

        when(processingService.process(first)).thenReturn(1);
        when(processingService.process(second)).thenReturn(1);
        when(processingService.process(third)).thenReturn(1);

        scheduler.tick();

        verify(linkMonitoringService).findMonitoredLinksBatch(0L, 2);
        verify(linkMonitoringService).findMonitoredLinksBatch(20L, 2);
        verify(linkMonitoringService, never()).findMonitoredLinksBatch(30L, 2);

        verify(processingService).process(first);
        verify(processingService).process(second);
        verify(processingService).process(third);
        verifyNoInteractions(notificationPublisher);
    }

    @Test
    void disableScheduler_doesNothing() {
        properties.setEnabled(false);

        scheduler.tick();

        verifyNoInteractions(linkMonitoringService);
        verifyNoInteractions(processingService);
        verifyNoInteractions(notificationPublisher);
    }

    @Test
    void processingFailure_doesNotStopScheduler_andPublishesFailureReport() {
        MonitoredLink first = new MonitoredLink(
                10L, URI.create("https://github.com/user/repo1"), List.of(1L), Instant.parse("2026-03-09T10:00:00Z"));

        MonitoredLink second = new MonitoredLink(
                20L, URI.create("https://github.com/user/repo2"), List.of(2L), Instant.parse("2026-03-09T11:00:00Z"));

        when(linkMonitoringService.findMonitoredLinksBatch(0L, 2)).thenReturn(List.of(first, second));
        when(linkMonitoringService.findMonitoredLinksBatch(20L, 2)).thenReturn(List.of());

        when(processingService.process(first)).thenThrow(new RuntimeException("GitHub 500"));
        when(processingService.process(second)).thenReturn(1);

        scheduler.tick();

        verify(processingService).process(first);
        verify(processingService).process(second);
        verify(linkMonitoringService).findMonitoredLinksBatch(0L, 2);
        verify(linkMonitoringService).findMonitoredLinksBatch(20L, 2);

        ArgumentCaptor<BotNotification> captor = ArgumentCaptor.forClass(BotNotification.class);
        verify(notificationPublisher).publish(captor.capture());

        BotNotification report = captor.getValue();
        assertThat(report.type()).isEqualTo(NotificationType.PROCESSING_FAILURE_REPORT);
        assertThat(report.tgChatIds()).containsExactly(1L);
        assertThat(report.text()).contains("https://github.com/user/repo1");
        assertThat(report.text()).contains("GitHub 500");
    }

    @Test
    void processingFailure_groupsFailuresByChatId() {
        MonitoredLink first = new MonitoredLink(
                10L,
                URI.create("https://github.com/user/repo1"),
                List.of(1L, 2L),
                Instant.parse("2026-03-09T10:00:00Z"));

        MonitoredLink second = new MonitoredLink(
                20L, URI.create("https://github.com/user/repo2"), List.of(2L), Instant.parse("2026-03-09T11:00:00Z"));

        when(linkMonitoringService.findMonitoredLinksBatch(0L, 2)).thenReturn(List.of(first, second));
        when(linkMonitoringService.findMonitoredLinksBatch(20L, 2)).thenReturn(List.of());

        when(processingService.process(first)).thenThrow(new RuntimeException("GitHub 500"));
        when(processingService.process(second)).thenThrow(new RuntimeException("StackOverflow 503"));

        scheduler.tick();

        ArgumentCaptor<BotNotification> captor = ArgumentCaptor.forClass(BotNotification.class);
        verify(notificationPublisher, times(2)).publish(captor.capture());

        List<BotNotification> reports = captor.getAllValues();
        assertThat(reports).hasSize(2);
        assertThat(reports).allMatch(notification -> notification.type() == NotificationType.PROCESSING_FAILURE_REPORT);

        BotNotification chat1Report = reports.stream()
                .filter(notification -> notification.tgChatIds().equals(List.of(1L)))
                .findFirst()
                .orElseThrow();

        BotNotification chat2Report = reports.stream()
                .filter(notification -> notification.tgChatIds().equals(List.of(2L)))
                .findFirst()
                .orElseThrow();

        assertThat(chat1Report.text()).contains("https://github.com/user/repo1");
        assertThat(chat1Report.text()).doesNotContain("https://github.com/user/repo2");

        assertThat(chat2Report.text()).contains("https://github.com/user/repo1");
        assertThat(chat2Report.text()).contains("https://github.com/user/repo2");
    }
}
