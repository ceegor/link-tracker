package backend.academy.linktracker.bot.command.impl;

import backend.academy.linktracker.bot.command.BotCommand;
import backend.academy.linktracker.bot.command.CommandContext;
import backend.academy.linktracker.bot.conversation.ConversationService;
import org.springframework.stereotype.Component;

@Component
public class UntrackCommand implements BotCommand {
    private final ConversationService conversations;

    public UntrackCommand(ConversationService conversations) {
        this.conversations = conversations;
    }

    @Override
    public String name() {
        return "untrack";
    }

    @Override
    public String description() {
        return "Прекратить отслеживание ссылки";
    }

    @Override
    public String handle(CommandContext context) {
        conversations.startUntrack(context.chatId());
        return "Пришлите ссылку, которую нужно удалить из отслеживания.";
    }
}
