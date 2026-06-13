package backend.academy.linktracker.bot.api;

import backend.academy.linktracker.bot.api.dto.BotNotification;
import backend.academy.linktracker.bot.telegram.TelegramSender;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import backend.academy.linktracker.bot.metrics.BotMetrics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BotNotificationHandler {

    private final TelegramSender sender;
    private final BotMetrics metrics;

    public void handle(BotNotification notification) {
        log.atInfo()
                .addKeyValue("type", notification.type())
                .addKeyValue("tgChatIdsCount", notification.tgChatIds().size())
                .log("Incoming bot notification");

        List<Long> failedChatIds = new ArrayList<>();
        Exception firstFailure = null;

        for (Long chatId : notification.tgChatIds()) {
            try {
                sender.sendMessage(chatId, notification.text());
                metrics.incrementSentNotification();
            } catch (Exception e) {
                if (firstFailure == null) {
                    firstFailure = e;
                }

                failedChatIds.add(chatId);

                log.atError()
                        .addKeyValue("chatId", chatId)
                        .addKeyValue("type", notification.type())
                        .setCause(e)
                        .log("Failed to deliver notification to chat");
            }
        }

        if (!failedChatIds.isEmpty()) {
            throw new NotificationDeliveryException(failedChatIds, firstFailure);
        }
    }
}
