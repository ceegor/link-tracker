package backend.academy.linktracker.bot.command;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public interface CommandRegistry {
    Optional<BotCommand> find(String name);

    Collection<BotCommand> all();

    default List<BotCommand> allSorted() {
        return all().stream()
                .sorted(Comparator.comparing(c -> c.name().toLowerCase(Locale.ROOT)))
                .toList();
    }
}
