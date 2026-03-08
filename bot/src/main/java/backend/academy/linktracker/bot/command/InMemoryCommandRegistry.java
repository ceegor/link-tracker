package backend.academy.linktracker.bot.command;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class InMemoryCommandRegistry implements CommandRegistry {

    private final Map<String, BotCommand> commands;

    public InMemoryCommandRegistry(List<BotCommand> commands) {
        this.commands = commands.stream()
                .collect(Collectors.toUnmodifiableMap(
                        c -> c.name().toLowerCase(Locale.ROOT), Function.identity(), (a, _) -> {
                            throw new IllegalStateException("Duplicate command name: " + a.name());
                        }));
    }

    @Override
    public Optional<BotCommand> find(@Nullable String name) {
        if (name == null) return Optional.empty();
        return Optional.ofNullable(commands.get(name.toLowerCase(Locale.ROOT)));
    }

    @Override
    public Collection<BotCommand> all() {
        return commands.values();
    }
}
