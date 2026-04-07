package backend.academy.linktracker.bot.message;

import backend.academy.linktracker.bot.conversation.ConversationService;
import backend.academy.linktracker.bot.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.scrapper.ScrapperClientException;
import backend.academy.linktracker.bot.scrapper.dto.AddLinkRequest;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class TrackConversationStepHandler implements ConversationStepHandler<ConversationService.TrackSession> {

    public static final String SKIP = "/skip";

    private static final String TRACK_ASK_TAGS = "Пришлите теги через запятую или /skip, чтобы пропустить.";
    private static final String TRACK_ASK_FILTERS = "Пришлите фильтры через запятую или /skip, чтобы пропустить.";
    private static final String TRACK_OK = "Ссылка добавлена в отслеживание.";
    private static final String TRACK_EXISTS = "Ссылка уже отслеживается.";
    private static final String TRACK_BAD_URL = "Некорректная ссылка. Попробуйте ещё раз.";
    private static final String TRACK_FAILED = "Не удалось добавить ссылку. Попробуйте позже.";

    private final ConversationService conversationService;
    private final ScrapperClient scrapper;

    public TrackConversationStepHandler(ConversationService conversationService, ScrapperClient scrapper) {
        this.conversationService = conversationService;
        this.scrapper = scrapper;
    }

    @Override
    public Class<ConversationService.TrackSession> sessionType() {
        return ConversationService.TrackSession.class;
    }

    @Override
    public String handle(long chatId, ConversationService.TrackSession session, String text) {
        return switch (session.step()) {
            case WAITING_LINK -> {
                var link = ConversationInputParser.parseSupportedUri(text);
                if (link == null) {
                    yield TRACK_BAD_URL;
                }

                conversationService.put(
                        chatId,
                        new ConversationService.TrackSession(
                                ConversationService.TrackStep.WAITING_TAGS, link, List.of(), List.of()));
                yield TRACK_ASK_TAGS;
            }
            case WAITING_TAGS -> {
                var tags = ConversationInputParser.parseListOrEmpty(text, SKIP);
                conversationService.put(
                        chatId,
                        new ConversationService.TrackSession(
                                ConversationService.TrackStep.WAITING_FILTERS, session.link(), tags, List.of()));
                yield TRACK_ASK_FILTERS;
            }
            case WAITING_FILTERS -> {
                var filters = ConversationInputParser.parseListOrEmpty(text, SKIP);
                try {
                    scrapper.addLink(chatId, new AddLinkRequest(session.link(), session.tags(), filters));
                    conversationService.clear(chatId);
                    yield TRACK_OK;
                } catch (ScrapperClientException ex) {
                    conversationService.clear(chatId);
                    if (ex.statusCode() == 409) {
                        yield TRACK_EXISTS;
                    }
                    yield TRACK_FAILED;
                }
            }
        };
    }
}
