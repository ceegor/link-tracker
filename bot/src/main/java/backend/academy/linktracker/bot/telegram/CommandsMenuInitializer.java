package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.command.CommandRegistry;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.pengrad.telegrambot.model.BotCommand;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CommandsMenuInitializer {

    private final TelegramSender sender;
    private final CommandRegistry registry;
    private final TelegramProperties properties;

    public CommandsMenuInitializer(TelegramSender sender, CommandRegistry registry, TelegramProperties properties) {
        this.sender = sender;
        this.registry = registry;
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initMenu() {
        if (!properties.isCommandsMenuEnabled()) {
            log.atDebug().log("Telegram commands menu initialization is disabled");
            return;
        }
        
        BotCommand[] commands = registry.allSorted().stream()
                .map(c -> new BotCommand(c.name(), c.description()))
                .toArray(BotCommand[]::new);

        sender.setMyCommands(commands);

        log.atInfo().addKeyValue("commandsCount", commands.length).log("Telegram commands menu has been set");
    }
}
