package backend.academy.linktracker.bot.telegram;

import com.pengrad.telegrambot.model.BotCommand;

public interface TelegramSender {
    void sendMessage(long chatId, String text);

    void setMyCommands(BotCommand[] commands);
}
