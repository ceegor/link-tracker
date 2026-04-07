package backend.academy.linktracker.bot.message;

import backend.academy.linktracker.bot.conversation.ConversationService;

public interface ConversationStepHandler<T extends ConversationService.Session> {

    Class<T> sessionType();

    String handle(long chatId, T session, String text);
}
