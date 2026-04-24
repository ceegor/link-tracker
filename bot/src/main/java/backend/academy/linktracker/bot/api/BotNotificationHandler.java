package backend.academy.linktracker.bot.api;

import backend.academy.linktracker.bot.api.dto.BotNotification;
import backend.academy.linktracker.bot.telegram.TelegramSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class BotNotificationHandler {

    private final TelegramSender sender;

    public BotNotificationHandler(TelegramSender sender) {
        this.sender = sender;
    }

    public void handle(BotNotification notification) {
        log.atInfo()
                .addKeyValue("type", notification.type())
                .addKeyValue("tgChatIdsCount", notification.tgChatIds().size())
                .log("Incoming bot notification");

        for (Long chatId : notification.tgChatIds()) {
            try {
                sender.sendMessage(chatId, notification.text());
            } catch (Exception e) {
                log.atError()
                        .addKeyValue("chatId", chatId)
                        .addKeyValue("type", notification.type())
                        .setCause(e)
                        .log("Failed to deliver notification to chat");
            }
        }
    }
}
