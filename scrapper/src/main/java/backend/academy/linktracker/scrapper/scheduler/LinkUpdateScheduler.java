package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.bot.BotClient;
import backend.academy.linktracker.scrapper.bot.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.checker.CompositeLinkChecker;
import backend.academy.linktracker.scrapper.domain.service.LinkMonitoringService;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import java.time.Instant;
import java.util.ArrayList;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class LinkUpdateScheduler {

    private final SchedulerProperties props;
    private final LinkMonitoringService linkMonitoringService;
    private final CompositeLinkChecker checker;
    private final BotClient botClient;

    public LinkUpdateScheduler(
            SchedulerProperties props,
            LinkMonitoringService linkMonitoringService,
            CompositeLinkChecker checker,
            BotClient botClient) {
        this.props = props;
        this.linkMonitoringService = linkMonitoringService;
        this.checker = checker;
        this.botClient = botClient;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void tick() {
        if (!props.isEnabled()) return;

        int sent = 0;

        for (var link : linkMonitoringService.findAllMonitoredLinks()) {
            try {
                Instant current = checker.fetchLastUpdated(link.url());
                Instant prev = link.lastUpdated();

                if (prev == null) {
                    linkMonitoringService.updateLastUpdated(link.id(), current);
                    continue;
                }

                if (current.isAfter(prev)) {
                    var update = new LinkUpdate(
                            link.id(),
                            link.url(),
                            "Обнаружено обновление: " + link.url(),
                            new ArrayList<>(link.chatIds()));

                    botClient.sendUpdate(update);

                    linkMonitoringService.updateLastUpdated(link.id(), current);
                    sent++;
                }
            } catch (Exception e) {
                log.atWarn().addKeyValue("url", link.url()).setCause(e).log("Failed to check link");
            }
        }

        log.atInfo().addKeyValue("sentUpdates", sent).log("Scheduler tick completed");
    }
}
