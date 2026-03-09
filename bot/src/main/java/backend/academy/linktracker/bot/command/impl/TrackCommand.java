package backend.academy.linktracker.bot.command.impl;

import backend.academy.linktracker.bot.command.BotCommand;
import backend.academy.linktracker.bot.command.CommandContext;
import backend.academy.linktracker.bot.conversation.ConversationService;
import org.springframework.stereotype.Component;

@Component
public class TrackCommand implements BotCommand {

    private final ConversationService conversations;

    public TrackCommand(ConversationService conversations) {
        this.conversations = conversations;
    }

    @Override
    public String name() {
        return "track";
    }

    @Override
    public String description() {
        return "Начать отслеживание ссылки";
    }

    @Override
    public String handle(CommandContext context) {
        conversations.startTrack(context.chatId());
        return "Пришлите ссылку для отслеживания.";
    }
}
