package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.message.IncomingMessageHandler;
import backend.academy.linktracker.bot.scrapper.ScrapperClientException;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TelegramUpdateProcessor {

    private final IncomingMessageHandler handler;
    private final TelegramSender sender;

    public TelegramUpdateProcessor(IncomingMessageHandler handler, TelegramSender sender) {
        this.handler = handler;
        this.sender = sender;
    }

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

        log.atInfo()
                .addKeyValue("updateId", update.updateId())
                .addKeyValue("chatId", chatId)
                .addKeyValue("userId", userId)
                .addKeyValue("text", text)
                .log("Incoming message");

        try {
            handler.handle(text, chatId, userId).ifPresent(reply -> sender.sendMessage(chatId, reply));
        } catch (ScrapperClientException e) {
            log.atError()
                    .addKeyValue("updateId", update.updateId())
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log("Failed to process update because scrapper is unavailable");
            sender.sendMessage(chatId, "Не удалось связаться с сервером обслуживания. Попробуйте позже");
        } catch (Exception e) {
            log.atError()
                    .addKeyValue("updateId", update.updateId())
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log("Failed to process update");
            sender.sendMessage(chatId, "Произошла ошибка при обработке команды. Попробуйте позже.");
        }
    }
}
