package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.message.IncomingMessageHandler;
import backend.academy.linktracker.bot.metrics.BotMetrics;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TelegramUpdateProcessor {

    private final IncomingMessageHandler handler;
    private final TelegramSender sender;
    private final BotMetrics metrics;

    public void process(Update update) {
        if (update == null) {
            return;
        }

        Message message = update.message();
        if (message == null || message.chat() == null) {
            return;
        }

        String text = message.text();
        if (text == null || text.isBlank()) {
            return;
        }

        long chatId = message.chat().id();
        long userId = message.from() != null ? message.from().id() : 0L;
        metrics.incrementTelegramRequest(text.trim().startsWith("/") ? "command" : "message");

        log.atInfo()
                .addKeyValue("updateId", update.updateId())
                .addKeyValue("chatId", chatId)
                .addKeyValue("userId", userId)
                .addKeyValue("text", text)
                .log("Incoming message");

        try {
            handler.handle(text, chatId, userId).ifPresent(reply -> sender.sendMessage(chatId, reply));
        } catch (Exception e) {
            log.atError()
                    .addKeyValue("updateId", update.updateId())
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("exceptionType", e.getClass().getSimpleName())
                    .setCause(e)
                    .log("Failed to process update");
            sender.sendMessage(chatId, "Произошла ошибка при обработке команды. Попробуйте позже.");
        }
    }
}
