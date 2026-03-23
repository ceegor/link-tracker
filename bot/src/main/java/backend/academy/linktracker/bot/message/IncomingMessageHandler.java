package backend.academy.linktracker.bot.message;

import backend.academy.linktracker.bot.command.CommandDispatcher;
import backend.academy.linktracker.bot.conversation.ConversationService;
import backend.academy.linktracker.bot.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.scrapper.ScrapperClientException;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class IncomingMessageHandler {

    private static final String CANCELLED = "Операция отклонена.";
    private static final String SKIP = "/skip";
    private static final String CANCEL = "/cancel";
    private static final String PREVIOUS_OPERATION_CANCELLED = "Предыдущая операция отменена.\n\n";

    private final CommandDispatcher dispatcher;
    private final ConversationService conversationService;
    private final ConversationStepRouter conversationStepRouter;
    private final ScrapperClient scrapper;

    public IncomingMessageHandler(
            CommandDispatcher dispatcher,
            ConversationService conversationService,
            ConversationStepRouter conversationStepRouter,
            ScrapperClient scrapper) {
        this.dispatcher = dispatcher;
        this.conversationService = conversationService;
        this.conversationStepRouter = conversationStepRouter;
        this.scrapper = scrapper;
    }

    public Optional<String> handle(@Nullable String text, long chatId, long userId) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }

        String trimmed = text.trim();
        var session = conversationService.get(chatId);

        if (session != null && trimmed.startsWith("/")) {
            String token = ConversationInputParser.commandToken(trimmed);

            if (token.equalsIgnoreCase(SKIP)) {
                return Optional.of(handleConversationStep(chatId, session, SKIP));
            }

            if (token.equalsIgnoreCase(CANCEL)) {
                conversationService.clear(chatId);
                return Optional.of(CANCELLED);
            }

            conversationService.clear(chatId);
            ensureChatRegistered(chatId);
            return dispatcher.dispatch(trimmed, chatId, userId).map(PREVIOUS_OPERATION_CANCELLED::concat);
        }

        if (session != null) {
            return Optional.of(handleConversationStep(chatId, session, trimmed));
        }

        if (trimmed.startsWith("/")) {
            ensureChatRegistered(chatId);
        }

        return dispatcher.dispatch(trimmed, chatId, userId);
    }

    private String handleConversationStep(long chatId, ConversationService.Session session, String text) {
        return conversationStepRouter.handle(chatId, session, text).orElseGet(() -> {
            conversationService.clear(chatId);
            return CANCELLED;
        });
    }

    private void ensureChatRegistered(long chatId) {
        try {
            scrapper.registerChat(chatId);
        } catch (ScrapperClientException ex) {
            if (ex.statusCode() == 409) {
                return;
            }
            throw ex;
        }
    }
}
