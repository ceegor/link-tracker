package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.domain.service.LinkMonitoringService;
import backend.academy.linktracker.scrapper.domain.service.LinkUpdateProcessingService;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class LinkUpdateScheduler {

    private final SchedulerProperties props;
    private final LinkMonitoringService linkMonitoringService;
    private final LinkUpdateProcessingService processingService;

    public LinkUpdateScheduler(
            SchedulerProperties props,
            LinkMonitoringService linkMonitoringService,
            LinkUpdateProcessingService processingService) {
        this.props = props;
        this.linkMonitoringService = linkMonitoringService;
        this.processingService = processingService;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void tick() {
        if (!props.isEnabled()) return;

        long afterLinkId = 0L;
        int processedLinks = 0;
        int sentUpdates = 0;
        int failedLinks = 0;

        while (true) {
            var batch = linkMonitoringService.findMonitoredLinksBatch(afterLinkId, props.getBatchSize());
            if (batch.isEmpty()) {
                break;
            }

            for (var link : batch) {
                try {
                    sentUpdates += processingService.process(link);
                    processedLinks++;
                } catch (Exception e) {
                    failedLinks++;
                    log.atWarn()
                            .addKeyValue("linkId", link.id())
                            .addKeyValue("url", link.url())
                            .setCause(e)
                            .log("Failed to process monitored link");
                }

                afterLinkId = link.id();
            }

            if (batch.size() < props.getBatchSize()) {
                break;
            }
        }

        log.atInfo()
                .addKeyValue("processedLinks", processedLinks)
                .addKeyValue("sentUpdates", sentUpdates)
                .addKeyValue("failedLinks", failedLinks)
                .log("Scheduler tick completed");
    }
}
