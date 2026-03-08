package backend.academy.linktracker.bot.telegram;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.request.SetMyCommands;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TelegramBotSender implements TelegramSender {

    private final TelegramBot bot;

    public TelegramBotSender(TelegramBot bot) {
        this.bot = bot;
    }

    @Override
    public void sendMessage(long chatId, String text) {
        var response = bot.execute(new SendMessage(chatId, text));
        if (!response.isOk()) {
            log.atError()
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("errorCode", response.errorCode())
                    .addKeyValue("description", response.description())
                    .log("Failed to send message");
        } else {
            log.atDebug().addKeyValue("chatId", chatId).log("Message sent");
        }
    }

    @Override
    public void setMyCommands(BotCommand[] commands) {
        var response = bot.execute(new SetMyCommands(commands));
        if (!response.isOk()) {
            log.atError()
                    .addKeyValue("errorCode", response.errorCode())
                    .addKeyValue("description", response.description())
                    .log("Failed to set Telegram bot commands");
        }
    }
}
