package backend.academy.linktracker.scrapper.domain.service;

import backend.academy.linktracker.scrapper.bot.BotClient;
import backend.academy.linktracker.scrapper.bot.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.checker.CompositeLinkChecker;
import backend.academy.linktracker.scrapper.checker.DetectedLinkUpdate;
import backend.academy.linktracker.scrapper.checker.LinkCheckResult;
import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.util.PreviewUtils;
import java.util.ArrayList;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LinkUpdateProcessingService {

    private final LinkMonitoringService linkMonitoringService;
    private final CompositeLinkChecker checker;
    private final BotClient botClient;

    public LinkUpdateProcessingService(
            LinkMonitoringService linkMonitoringService, CompositeLinkChecker checker, BotClient botClient) {
        this.linkMonitoringService = linkMonitoringService;
        this.checker = checker;
        this.botClient = botClient;
    }

    @Transactional
    public int process(MonitoredLink link) {
        LinkCheckResult result = checker.check(link.url(), link.lastUpdated());

        if (link.lastUpdated() == null) {
            linkMonitoringService.updateLastUpdated(link.id(), result.lastUpdated());
            return 0;
        }

        int sent = 0;
        for (DetectedLinkUpdate update : result.updates()) {
            botClient.sendUpdate(new LinkUpdate(
                    link.id(), link.url(), buildDescription(link, update), new ArrayList<>(link.chatIds())));
            sent++;
        }

        if (result.lastUpdated() != null && result.lastUpdated().isAfter(link.lastUpdated())) {
            linkMonitoringService.updateLastUpdated(link.id(), result.lastUpdated());
        }

        return sent;
    }

    private String buildDescription(MonitoredLink link, DetectedLinkUpdate update) {
        return ("Обновление по ссылке: %s%n"
                        + "Тип: %s%n"
                        + "Заголовок: %s%n"
                        + "Автор: %s%n"
                        + "Дата: %s%n"
                        + "Превью: %s")
                .formatted(
                        link.url(),
                        safe(update.eventType()),
                        safe(update.title()),
                        safe(update.author()),
                        update.createdAt(),
                        PreviewUtils.normalizePreview(update.preview()));
    }

    private static String safe(@Nullable String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
