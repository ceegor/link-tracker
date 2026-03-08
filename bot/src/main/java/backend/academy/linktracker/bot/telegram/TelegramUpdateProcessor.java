package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.command.CommandDispatcher;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TelegramUpdateProcessor {

    private final CommandDispatcher dispatcher;
    private final TelegramSender sender;

    public TelegramUpdateProcessor(CommandDispatcher dispatcher, TelegramSender sender) {
        this.dispatcher = dispatcher;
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
            dispatcher.dispatch(text, chatId, userId).ifPresent(reply -> sender.sendMessage(chatId, reply));
        } catch (Exception e) {
            log.atError().addKeyValue("updateId", update.updateId()).setCause(e).log("Failed to process update");
        }
    }
}
