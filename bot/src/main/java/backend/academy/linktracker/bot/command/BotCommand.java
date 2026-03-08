package backend.academy.linktracker.bot.command;

public interface BotCommand {
    String name();

    String description();

    String handle(CommandContext context);
}
