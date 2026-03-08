package backend.academy.linktracker.bot.command;

public record CommandContext(long chatId, long userId, String rawText, String args) {}
