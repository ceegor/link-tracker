package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.bot.BotNotificationFactory;
import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.domain.model.LinkProcessingFailure;
import backend.academy.linktracker.scrapper.domain.model.LinkProcessingOutcome;
import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.service.LinkMonitoringService;
import backend.academy.linktracker.scrapper.domain.service.LinkUpdateProcessingService;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class LinkUpdateScheduler {

    private final SchedulerProperties props;
    private final LinkMonitoringService linkMonitoringService;
    private final LinkUpdateProcessingService processingService;
    private final NotificationPublisher notificationPublisher;
    private final BotNotificationFactory notificationFactory;
    private final Executor linkProcessingExecutor;

    public LinkUpdateScheduler(
            SchedulerProperties props,
            LinkMonitoringService linkMonitoringService,
            LinkUpdateProcessingService processingService,
            NotificationPublisher notificationPublisher,
            BotNotificationFactory notificationFactory,
            @Qualifier("linkProcessingExecutor") Executor linkProcessingExecutor) {
        this.props = props;
        this.linkMonitoringService = linkMonitoringService;
        this.processingService = processingService;
        this.notificationPublisher = notificationPublisher;
        this.notificationFactory = notificationFactory;
        this.linkProcessingExecutor = linkProcessingExecutor;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void tick() {
        if (!props.isEnabled()) return;

        long afterLinkId = 0L;
        int processedLinks = 0;
        int sentUpdates = 0;
        int failedLinks = 0;

        while (true) {
            List<MonitoredLink> batch =
                    linkMonitoringService.findMonitoredLinksBatch(afterLinkId, props.getBatchSize());

            if (batch.isEmpty()) {
                break;
            }

            List<LinkProcessingOutcome> outcomes = processBatch(batch);

            processedLinks += (int)
                    outcomes.stream().filter(LinkProcessingOutcome::isSuccess).count();

            sentUpdates += outcomes.stream()
                    .mapToInt(LinkProcessingOutcome::sentUpdates)
                    .sum();

            List<LinkProcessingFailure> failures = outcomes.stream()
                    .map(LinkProcessingOutcome::failure)
                    .filter(Objects::nonNull)
                    .toList();

            failedLinks += failures.size();

            publishFailureReports(failures);

            afterLinkId = batch.getLast().id();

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

    private List<LinkProcessingOutcome> processBatch(List<MonitoredLink> batch) {
        List<CompletableFuture<LinkProcessingOutcome>> futures = batch.stream()
                .map(link -> CompletableFuture.supplyAsync(() -> processLink(link), linkProcessingExecutor))
                .toList();

        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();

        return futures.stream().map(CompletableFuture::join).toList();
    }

    private LinkProcessingOutcome processLink(MonitoredLink link) {
        try {
            return LinkProcessingOutcome.success(processingService.process(link));
        } catch (Exception e) {
            log.atWarn()
                    .addKeyValue("linkId", link.id())
                    .addKeyValue("url", link.url())
                    .setCause(e)
                    .log("Failed to process monitored link");

            return LinkProcessingOutcome.failure(
                    new LinkProcessingFailure(link.id(), link.url(), link.chatIds(), failureReason(e)));
        }
    }

    private void publishFailureReports(List<LinkProcessingFailure> failures) {
        Map<Long, List<LinkProcessingFailure>> failuresByChatId = failures.stream()
                .flatMap(failure -> failure.chatIds().stream().map(chatId -> Map.entry(chatId, failure)))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey, Collectors.mapping(Map.Entry::getValue, Collectors.toList())));

        for (Map.Entry<Long, List<LinkProcessingFailure>> entry : failuresByChatId.entrySet()) {
            notificationPublisher.publish(
                    notificationFactory.processingFailureReport(entry.getKey(), entry.getValue()));
        }
    }

    private static String failureReason(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            return e.getClass().getSimpleName();
        }
        return e.getClass().getSimpleName() + ": " + message;
    }
}
