package backend.academy.linktracker.bot.command.impl;

import backend.academy.linktracker.bot.command.BotCommand;
import backend.academy.linktracker.bot.command.CommandContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class StartCommand implements BotCommand {

    public static final String WELCOME_MESSAGE =
            "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.";

    @Override
    public String name() {
        return "start";
    }

    @Override
    public String description() {
        return "Начать работу с ботом";
    }

    @Override
    public String handle(CommandContext context) {
        return WELCOME_MESSAGE;
    }
}
