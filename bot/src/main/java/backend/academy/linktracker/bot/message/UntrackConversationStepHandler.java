package backend.academy.linktracker.bot.message;

import backend.academy.linktracker.bot.conversation.ConversationService;
import backend.academy.linktracker.bot.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.scrapper.ScrapperClientException;
import backend.academy.linktracker.bot.scrapper.dto.RemoveLinkRequest;
import org.springframework.stereotype.Component;

@Component
public class UntrackConversationStepHandler implements ConversationStepHandler<ConversationService.UntrackSession> {

    private static final String UNTRACK_OK = "Ссылка удалена из отслеживания.";
    private static final String UNTRACK_NOT_FOUND = "Ссылка не найдена.";
    private static final String TRACK_BAD_URL = "Некорректная ссылка. Попробуйте ещё раз.";
    private static final String UNTRACK_FAILED = "Не удалось удалить ссылку. Попробуйте позже.";

    private final ConversationService conversationService;
    private final ScrapperClient scrapper;

    public UntrackConversationStepHandler(ConversationService conversationService, ScrapperClient scrapper) {
        this.conversationService = conversationService;
        this.scrapper = scrapper;
    }

    @Override
    public Class<ConversationService.UntrackSession> sessionType() {
        return ConversationService.UntrackSession.class;
    }

    @Override
    public String handle(long chatId, ConversationService.UntrackSession session, String text) {
        var link = ConversationInputParser.parseSupportedUri(text);
        if (link == null) {
            return TRACK_BAD_URL;
        }

        try {
            scrapper.removeLink(chatId, new RemoveLinkRequest(link));
            conversationService.clear(chatId);
            return UNTRACK_OK;
        } catch (ScrapperClientException ex) {
            conversationService.clear(chatId);
            if (ex.statusCode() == 404) {
                return UNTRACK_NOT_FOUND;
            }
            return UNTRACK_FAILED;
        }
    }
}
