package backend.academy.linktracker.bot.message;

import backend.academy.linktracker.bot.conversation.ConversationService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ConversationStepRouter {

    private final Map<Class<? extends ConversationService.Session>, ConversationStepHandler<?>> handlers;

    public ConversationStepRouter(List<ConversationStepHandler<?>> handlers) {
        this.handlers = handlers.stream()
                .collect(Collectors.toUnmodifiableMap(ConversationStepHandler::sessionType, Function.identity()));
    }

    public Optional<String> handle(long chatId, ConversationService.Session session, String text) {
        var handler = handlers.get(session.getClass());
        if (handler == null) {
            return Optional.empty();
        }

        return Optional.of(handleTyped(chatId, session, text, handler));
    }

    @SuppressWarnings("unchecked")
    private static <T extends ConversationService.Session> String handleTyped(
            long chatId, ConversationService.Session session, String text, ConversationStepHandler<?> handler) {
        return ((ConversationStepHandler<T>) handler).handle(chatId, (T) session, text);
    }
}
