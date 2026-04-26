package backend.academy.linktracker.scrapper.domain.service;

import backend.academy.linktracker.scrapper.bot.BotNotificationFactory;
import backend.academy.linktracker.scrapper.bot.NotificationPublisher;
import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.checker.CompositeLinkChecker;
import backend.academy.linktracker.scrapper.checker.DetectedLinkUpdate;
import backend.academy.linktracker.scrapper.checker.LinkCheckResult;
import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LinkUpdateProcessingService {

    private final LinkMonitoringService linkMonitoringService;
    private final CompositeLinkChecker checker;
    private final NotificationPublisher notificationPublisher;
    private final BotNotificationFactory notificationFactory;

    public LinkUpdateProcessingService(
            LinkMonitoringService linkMonitoringService,
            CompositeLinkChecker checker,
            NotificationPublisher notificationPublisher,
            BotNotificationFactory notificationFactory) {
        this.linkMonitoringService = linkMonitoringService;
        this.checker = checker;
        this.notificationPublisher = notificationPublisher;
        this.notificationFactory = notificationFactory;
    }

    @Transactional
    public int process(MonitoredLink link) {
        LinkCheckResult result = checker.check(link.url(), link.lastUpdated());

        if (link.lastUpdated() == null) {
            if (result.lastUpdated() != null) {
                linkMonitoringService.updateLastUpdated(link.id(), result.lastUpdated());
            }
            return 0;
        }

        int sent = 0;
        for (DetectedLinkUpdate update : result.updates()) {
            BotNotification notification = notificationFactory.linkUpdateNotification(link, update);
            notificationPublisher.publish(notification);
            sent++;
        }

        if (result.lastUpdated() != null && result.lastUpdated().isAfter(link.lastUpdated())) {
            linkMonitoringService.updateLastUpdated(link.id(), result.lastUpdated());
        }

        return sent;
    }
}
