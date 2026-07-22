package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.metrics.BotMetrics;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CommandDispatcher {

    public static final String UNKNOWN_COMMAND_MESSAGE =
            "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд.";

    private final CommandParser parser;
    private final CommandRegistry registry;
    private final BotMetrics metrics;

    public Optional<String> dispatch(String text, long chatId, long userId) {
        var parsedOpt = parser.parse(text);
        if (parsedOpt.isEmpty()) {
            return Optional.empty();
        }

        var parsed = parsedOpt.orElseThrow();
        metrics.incrementCommandRequest(parsed.name());
        var ctx = new CommandContext(chatId, userId, text, parsed.args());

        var commandOpt = registry.find(parsed.name());
        if (commandOpt.isEmpty()) {
            return Optional.of(UNKNOWN_COMMAND_MESSAGE);
        }

        var command = commandOpt.orElseThrow();
        return metrics.recordCommandDuration("command", parsed.name(), () -> Optional.of(command.handle(ctx)));
    }
}
