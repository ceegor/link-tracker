package backend.academy.linktracker.bot.command.impl;

import backend.academy.linktracker.bot.command.BotCommand;
import backend.academy.linktracker.bot.command.CommandContext;
import backend.academy.linktracker.bot.command.CommandRegistry;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class HelpCommand implements BotCommand {

    private final ObjectProvider<CommandRegistry> registryProvider;

    public HelpCommand(ObjectProvider<CommandRegistry> registryProvider) {
        this.registryProvider = registryProvider;
    }

    @Override
    public String name() {
        return "help";
    }

    @Override
    public String description() {
        return "Показать список доступных команд";
    }

    @Override
    public String handle(CommandContext context) {
        var registry = registryProvider.getObject();

        return registry.allSorted().stream()
                .map(c -> "/" + c.name() + " - " + c.description())
                .collect(Collectors.joining("\n"));
    }
}
