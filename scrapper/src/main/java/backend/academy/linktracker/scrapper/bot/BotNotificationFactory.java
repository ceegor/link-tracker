package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.bot.dto.NotificationType;
import backend.academy.linktracker.scrapper.checker.DetectedLinkUpdate;
import backend.academy.linktracker.scrapper.domain.model.LinkProcessingFailure;
import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.util.PreviewUtils;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class BotNotificationFactory {

    public BotNotification linkUpdateNotification(MonitoredLink link, DetectedLinkUpdate update) {
        String text = ("Обновление по ссылке: %s%n"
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

        return new BotNotification(NotificationType.LINK_UPDATE, text, update.author(), link.chatIds());
    }

    public BotNotification processingFailureReport(long chatId, List<LinkProcessingFailure> failures) {
        StringBuilder text = new StringBuilder("Не удалось обработать ссылки:\n");

        for (LinkProcessingFailure failure : failures) {
            text.append("- ")
                    .append(failure.url())
                    .append(" (")
                    .append(failure.reason())
                    .append(")\n");
        }

        text.append("\nПовторная попытка будет выполнена на следующем цикле проверки.");

        return new BotNotification(
                NotificationType.PROCESSING_FAILURE_REPORT, text.toString().trim(), List.of(chatId));
    }

    private static String safe(@Nullable String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
