package backend.academy.linktracker.bot.command;

import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class CommandDispatcher {

    public static final String UNKNOWN_COMMAND_MESSAGE =
            "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд.";

    private final CommandParser parser;
    private final CommandRegistry registry;

    public CommandDispatcher(CommandParser parser, CommandRegistry registry) {
        this.parser = parser;
        this.registry = registry;
    }

    public Optional<String> dispatch(String text, long chatId, long userId) {
        var parsedOpt = parser.parse(text);
        if (parsedOpt.isEmpty()) {
            return Optional.empty();
        }

        var parsed = parsedOpt.orElseThrow();
        var ctx = new CommandContext(chatId, userId, text, parsed.args());

        var commandOpt = registry.find(parsed.name());
        if (commandOpt.isEmpty()) {
            return Optional.of(UNKNOWN_COMMAND_MESSAGE);
        }

        var command = commandOpt.orElseThrow();
        var response = command.handle(ctx);
        return Optional.of(response);
    }
}
