package backend.academy.linktracker.bot.command.impl;

import backend.academy.linktracker.bot.command.BotCommand;
import backend.academy.linktracker.bot.command.CommandContext;
import backend.academy.linktracker.bot.conversation.ConversationService;
import org.springframework.stereotype.Component;

@Component
public class CancelCommand implements BotCommand {
    private final ConversationService conversations;

    public CancelCommand(ConversationService conversations) {
        this.conversations = conversations;
    }

    @Override
    public String name() {
        return "cancel";
    }

    @Override
    public String description() {
        return "Отменить текущую операцию";
    }

    @Override
    public String handle(CommandContext context) {
        conversations.clear(context.chatId());
        return "Операция отменена.";
    }
}
