package backend.academy.linktracker.scrapper.scheduler;

import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.service.LinkMonitoringService;
import backend.academy.linktracker.scrapper.domain.service.LinkUpdateProcessingService;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class LinkUpdateSchedulerTest {

    private LinkMonitoringService linkMonitoringService;
    private LinkUpdateProcessingService processingService;
    private SchedulerProperties properties;
    private LinkUpdateScheduler scheduler;

    @BeforeEach
    void setUp() {
        linkMonitoringService = mock(LinkMonitoringService.class);
        processingService = mock(LinkUpdateProcessingService.class);

        properties = new SchedulerProperties();
        properties.setEnabled(true);
        properties.setInterval(Duration.ofSeconds(1));
        properties.setBatchSize(2);

        scheduler = new LinkUpdateScheduler(properties, linkMonitoringService, processingService);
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
    }

    @Test
    void disableScheduler_doesNothing() {
        properties.setEnabled(false);

        scheduler.tick();

        verifyNoInteractions(linkMonitoringService);
        verifyNoInteractions(processingService);
    }

    @Test
    void processingFailure_doesNotStopScheduler() {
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
    }
}
