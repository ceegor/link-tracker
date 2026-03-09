package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.bot.BotClient;
import backend.academy.linktracker.scrapper.bot.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.checker.CompositeLinkChecker;
import backend.academy.linktracker.scrapper.domain.repository.InMemoryScrapperRepository;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.ArrayList;

@Component
@Slf4j
public class LinkUpdateScheduler {

    private final SchedulerProperties props;
    private final InMemoryScrapperRepository repo;
    private final CompositeLinkChecker checker;
    private final BotClient botClient;

    public LinkUpdateScheduler(SchedulerProperties props,
                               InMemoryScrapperRepository repo,
                               CompositeLinkChecker checker,
                               BotClient botClient) {
        this.props = props;
        this.repo = repo;
        this.checker = checker;
        this.botClient = botClient;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void tick() {
        if (!props.isEnabled())
            return;

        int sent = 0;

        for (var link : repo.allGlobalLinks()) {
            try {
                Instant current = checker.fetchLastUpdated(link.url());
                Instant prev = link.lastUpdated();

                if (prev == null) {
                    link.lastUpdated(current);
                    continue;
                }

                if (current.isAfter(prev)) {
                    link.lastUpdated(current);

                    var update = new LinkUpdate(
                        link.id(),
                        link.url(),
                        "Обнаружено обновление: " + link.url(),
                        new ArrayList<>(link.watchers())
                    );

                    botClient.sendUpdate(update);
                    sent++;
                }
            } catch (Exception e) {
                log.atWarn()
                    .addKeyValue("url", link.url())
                    .setCause(e)
                    .log("Failed to check link");
            }
        }

        log.atInfo().addKeyValue("sentUpdates", sent).log("Scheduler tick completed");
    }
}
