package backend.academy.linktracker.bot.command.impl;

import backend.academy.linktracker.bot.command.BotCommand;
import backend.academy.linktracker.bot.command.CommandContext;
import backend.academy.linktracker.bot.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.scrapper.ScrapperClientException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class StartCommand implements BotCommand {

    public static final String WELCOME_MESSAGE =
            "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.";

    private final ScrapperClient scrapperClient;

    public StartCommand(ScrapperClient scrapperClient) {
        this.scrapperClient = scrapperClient;
    }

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
        try {
            scrapperClient.registerChat(context.chatId());
        } catch (ScrapperClientException ex) {
            if (ex.statusCode() != 409) {
                log.atWarn()
                        .addKeyValue("chatId", context.chatId())
                        .setCause(ex)
                        .log("Failed to register chat in scrapper");
            }
        } catch (Exception ex) {
            log.atWarn()
                    .addKeyValue("chatId", context.chatId())
                    .setCause(ex)
                    .log("Failed to register chat in scrapper");
        }

        return WELCOME_MESSAGE;
    }
}
