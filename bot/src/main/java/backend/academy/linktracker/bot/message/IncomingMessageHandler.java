package backend.academy.linktracker.bot.message;

import backend.academy.linktracker.bot.command.CommandDispatcher;
import backend.academy.linktracker.bot.conversation.ConversationService;
import backend.academy.linktracker.bot.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.scrapper.ScrapperClientException;
import backend.academy.linktracker.bot.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.bot.scrapper.dto.RemoveLinkRequest;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class IncomingMessageHandler {

    private static final String CANCELLED = "Операция отклонена.";
    private static final String SKIP = "/skip";
    private static final String CANCEL = "/cancel";

    private static final String TRACK_ASK_LINK = "Пришлите ссылку для отслеживания.";
    private static final String TRACK_ASK_TAGS = "Пришлите теги через запятую или /skip, чтобы пропустить.";
    private static final String TRACK_ASK_FILTERS = "Пришлите фильтры через запятую или /skip, чтобы пропустить.";
    private static final String TRACK_OK = "Ссылка добавлена в отслеживание.";
    private static final String TRACK_EXISTS = "Ссылка уже отслеживается.";
    private static final String TRACK_BAD_URL = "Некорректная ссылка. Попробуйте ещё раз.";

    private static final String UNTRACK_ASK_LINK = "Пришлите ссылку, которую нужно удалить из отслеживания.";
    private static final String UNTRACK_OK = "Ссылка удалена из отслеживания.";
    private static final String UNTRACK_NOT_FOUND = "Ссылка не найдена.";

    private static final String LIST_EMPTY = "Список ссылок пуст.";

    private final CommandDispatcher dispatcher;
    private final ConversationService conversationService;
    private final ScrapperClient scrapper;

    public IncomingMessageHandler(
            CommandDispatcher dispatcher, ConversationService conversationService, ScrapperClient scrapper) {
        this.dispatcher = dispatcher;
        this.conversationService = conversationService;
        this.scrapper = scrapper;
    }

    public Optional<String> handle(String text, long chatId, long userId) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }

        String trimmed = text.trim();

        var session = conversationService.get(chatId);

        if (session != null && trimmed.startsWith("/")) {
            String token = commandToken(trimmed);

            // /skip - часть диалога, поэтому не отправляем в dispatcher
            if (token.equalsIgnoreCase(SKIP)) {
                return Optional.of(handleConversationStep(chatId, session, SKIP));
            }

            if (token.equalsIgnoreCase(CANCEL)) {
                conversationService.clear(chatId);
                return Optional.of(CANCELLED);
            }

            conversationService.clear(chatId);
            ensureChatRegistered(chatId);
            return dispatcher
                    .dispatch(trimmed, chatId, userId)
                    .map(reply -> "Предыдущая операция отменена.\n\n" + reply);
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
        if (session instanceof ConversationService.TrackSession ts) {
            return handleTrack(chatId, ts, text);
        }
        if (session instanceof ConversationService.UntrackSession) {
            return handleUntrack(chatId, text);
        }
        conversationService.clear(chatId);
        return CANCELLED;
    }

    private String handleTrack(long chatId, ConversationService.TrackSession session, String text) {
        return switch (session.step()) {
            case WAITING_LINK -> {
                URI link = parseUri(text);
                if (link == null) yield TRACK_BAD_URL;

                conversationService.put(
                        chatId,
                        new ConversationService.TrackSession(
                                ConversationService.TrackStep.WAITING_TAGS, link, List.of(), List.of()));
                yield TRACK_ASK_TAGS;
            }
            case WAITING_TAGS -> {
                List<String> tags = parseListOrEmpty(text);
                var next = new ConversationService.TrackSession(
                        ConversationService.TrackStep.WAITING_FILTERS, session.link(), tags, List.of());
                conversationService.clear(chatId);
                conversationService.put(chatId, next);
                yield TRACK_ASK_FILTERS;
            }
            case WAITING_FILTERS -> {
                List<String> filters = parseListOrEmpty(text);
                try {
                    var req = new AddLinkRequest(session.link(), session.tags(), filters);
                    scrapper.addLink(chatId, req);
                    conversationService.clear(chatId);
                    yield TRACK_OK;
                } catch (ScrapperClientException ex) {
                    conversationService.clear(chatId);
                    if (ex.statusCode() == 409) yield TRACK_EXISTS;
                    yield "Не удалось добавить ссылку. Попробуйте позже.";
                }
            }
        };
    }

    private String handleUntrack(long chatId, String text) {
        URI link = parseUri(text);
        if (link == null) {
            return TRACK_BAD_URL;
        }
        try {
            scrapper.removeLink(chatId, new RemoveLinkRequest(link));
            conversationService.clear(chatId);
            return UNTRACK_OK;
        } catch (ScrapperClientException ex) {
            conversationService.clear(chatId);
            if (ex.statusCode() == 404) return UNTRACK_NOT_FOUND;
            return "Не удалось удалить ссылку. Попробуйте позже.";
        }
    }

    private static URI parseUri(String text) {
        try {
            URI uri = URI.create(text.trim());

            String scheme = uri.getScheme();
            String host = uri.getHost();

            if (scheme == null || host == null) {
                return null;
            }

            boolean httpScheme = scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https");
            boolean supportedHost = host.equalsIgnoreCase("github.com")
                    || host.equalsIgnoreCase("stackoverflow.com")
                    || host.endsWith(".stackoverflow.com");

            if (!httpScheme || !supportedHost) {
                return null;
            }

            return uri;
        } catch (Exception ex) {
            return null;
        }
    }

    private static List<String> parseListOrEmpty(String text) {
        if (text == null) return List.of();
        String t = text.trim();
        if (t.isBlank() || t.equalsIgnoreCase(SKIP)) {
            return List.of();
        }
        return Arrays.stream(t.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    private static String commandToken(String text) {
        if (text == null) return "";
        String t = text.trim();
        if (!t.startsWith("/")) return "";

        int space = t.indexOf(' ');
        String token = (space >= 0) ? t.substring(0, space) : t;

        int at = token.indexOf('@');
        if (at >= 0) token = token.substring(0, at);

        return token;
    }

    private void ensureChatRegistered(long chatId) {
        try {
            scrapper.registerChat(chatId);
        } catch (ScrapperClientException ex) {
            if (ex.statusCode() == 409) return;
            throw ex;
        }
    }
}
