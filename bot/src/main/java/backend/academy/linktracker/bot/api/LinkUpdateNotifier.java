package backend.academy.linktracker.bot.api;

import backend.academy.linktracker.bot.api.dto.LinkUpdate;
import backend.academy.linktracker.bot.telegram.TelegramSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LinkUpdateNotifier {

    private final TelegramSender sender;

    public LinkUpdateNotifier(TelegramSender sender) {
        this.sender = sender;
    }

    public void notify(LinkUpdate update) {
        String message = formatMessage(update);

        log.atInfo()
                .addKeyValue("updateId", update.id())
                .addKeyValue("url", update.url())
                .addKeyValue("tgChatIdsCount", update.tgChatIds().size())
                .log("Incoming link update");

        for (Long chatId : update.tgChatIds()) {
            try {
                sender.sendMessage(chatId, message);
            } catch (Exception e) {
                log.atError()
                        .addKeyValue("chatId", chatId)
                        .addKeyValue("updateId", update.id())
                        .setCause(e)
                        .log("Failed to notify chat about update");
            }
        }
    }

    private static String formatMessage(LinkUpdate update) {
        if (update.description() != null && !update.description().isBlank()) {
            return update.description();
        }
        return "Обнаружено обновление: " + update.url();
    }
}
