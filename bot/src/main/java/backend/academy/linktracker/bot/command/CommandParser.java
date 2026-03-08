package backend.academy.linktracker.bot.command;

import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class CommandParser {

    /**
     * Telegram может присылать команды в виде "/start@BotName" (например, в групповых чатах).
     * Поэтому мы отрезаем часть после '@', чтобы корректно матчить команды в реестре.
     *
     * Аргументы (текст после пробела) сейчас не используются для /start и /help, но это стандартный
     * формат команд и, возможно, пригодится для будущих команд (например, "/track <url>").
     */
    public Optional<ParsedCommand> parse(@Nullable String text) {
        if (text == null) return Optional.empty();

        String trimmed = text.trim();
        if (!trimmed.startsWith("/")) {
            return Optional.empty();
        }

        String withoutSlash = trimmed.substring(1);

        String token = withoutSlash.split("\\s+", 2)[0];
        String name = token.split("@", 2)[0].trim().toLowerCase(Locale.ROOT);

        if (name.isBlank()) {
            return Optional.empty();
        }

        String args = "";
        int firstSpace = withoutSlash.indexOf(' ');
        if (firstSpace >= 0 && firstSpace + 1 < withoutSlash.length()) {
            args = withoutSlash.substring(firstSpace + 1).trim();
        }

        return Optional.of(new ParsedCommand(name, args));
    }
}
