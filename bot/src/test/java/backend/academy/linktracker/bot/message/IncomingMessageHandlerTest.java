package backend.academy.linktracker.bot.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.command.CommandDispatcher;
import backend.academy.linktracker.bot.conversation.ConversationService;
import backend.academy.linktracker.bot.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.scrapper.ScrapperClientException;
import backend.academy.linktracker.bot.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.bot.scrapper.dto.ApiErrorResponse;
import backend.academy.linktracker.bot.scrapper.dto.LinkResponse;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

public class IncomingMessageHandlerTest {

    private CommandDispatcher dispatcher;
    private ConversationService conversationService;
    private ScrapperClient scrapperClient;
    private IncomingMessageHandler handler;

    @BeforeEach
    void setUp() {
        dispatcher = Mockito.mock(CommandDispatcher.class);
        conversationService = new ConversationService();
        scrapperClient = Mockito.mock(ScrapperClient.class);
        var trackHandler = new TrackConversationStepHandler(conversationService, scrapperClient);
        var untrackHandler = new UntrackConversationStepHandler(conversationService, scrapperClient);
        var conversationStepRouter = new ConversationStepRouter(List.of(trackHandler, untrackHandler));
        handler = new IncomingMessageHandler(dispatcher, conversationService, conversationStepRouter, scrapperClient);
    }

    @Test
    void trackFlow_withCorrectLinkTagsAndFilters_addsLink() {
        conversationService.startTrack(1L);

        when(scrapperClient.addLink(eq(1L), any(AddLinkRequest.class)))
                .thenReturn(new LinkResponse(
                        1L, URI.create("https://github.com/user/repo"), List.of("work"), List.of("java")));

        Optional<String> step1 = handler.handle("https://github.com/user/repo", 1L, 10L);
        Optional<String> step2 = handler.handle("work", 1L, 10L);
        Optional<String> step3 = handler.handle("java", 1L, 10L);

        assertThat(step1).hasValueSatisfying(text -> assertThat(text).contains("Пришлите теги"));
        assertThat(step2).hasValueSatisfying(text -> assertThat(text).contains("Пришлите фильтры"));
        assertThat(step3).hasValueSatisfying(text -> assertThat(text).contains("Ссылка добавлена"));
        assertThat(conversationService.get(1L)).isNull();
    }

    @Test
    void trackFlow_withInvalidLink_returnsErrorMessage() {
        conversationService.startTrack(1L);

        Optional<String> result = handler.handle("tbank://github.com/user/repo", 1L, 10L);

        assertThat(result).hasValueSatisfying(text -> assertThat(text).contains("Некорректная ссылка"));
    }

    @Test
    void trackFlow_duplicateLink_returnsAlreadyTrackedMessage() {
        conversationService.startTrack(1L);

        when(scrapperClient.addLink(eq(1L), any(AddLinkRequest.class)))
                .thenThrow(new ScrapperClientException(
                        409,
                        new ApiErrorResponse("Link already tracked", "409", "Conflict", "duplicate", List.of()),
                        null));

        Optional<String> step1 = handler.handle("https://github.com/user/repo", 1L, 10L);
        Optional<String> step2 = handler.handle("/skip", 1L, 10L);
        Optional<String> step3 = handler.handle("/skip", 1L, 10L);

        assertThat(step1).hasValueSatisfying(text -> assertThat(text).contains("Пришлите теги"));
        assertThat(step2).hasValueSatisfying(text -> assertThat(text).contains("Пришлите фильтры"));
        assertThat(step3).hasValueSatisfying(text -> assertThat(text).contains("Ссылка уже отслеживается"));
    }

    @Test
    void cancel_duringTrack_clearsConversation() {
        conversationService.startTrack(1L);

        Optional<String> result = handler.handle("/cancel", 1L, 10L);

        assertThat(result).hasValueSatisfying(text -> assertThat(text).contains("Операция отклонена"));
        assertThat(conversationService.get(1L)).isNull();
    }

    @Test
    void anotherCommand_duringTrack_cancelPreviousOperation() {
        conversationService.startTrack(1L);

        when(dispatcher.dispatch("/help", 1L, 10L)).thenReturn(Optional.of("/help - Показать список доступных команд"));

        Optional<String> result = handler.handle("/help", 1L, 10L);

        assertThat(result).hasValueSatisfying(text -> assertThat(text).contains("Предыдущая операция отменена"));
        assertThat(result).hasValueSatisfying(text -> assertThat(text).contains("/help"));
        assertThat(conversationService.get(1L)).isNull();
    }

    @Test
    void skip_duringTrackTagsAndFilters_isHandledAsDialogStep() {
        conversationService.startTrack(1L);

        when(scrapperClient.addLink(eq(1L), any(AddLinkRequest.class)))
                .thenReturn(new LinkResponse(1L, URI.create("https://github.com/user/repo"), List.of(), List.of()));

        Optional<String> step1 = handler.handle("https://github.com/user/repo", 1L, 10L);
        Optional<String> step2 = handler.handle("/skip", 1L, 10L);
        Optional<String> step3 = handler.handle("/skip", 1L, 10L);

        assertThat(step1).hasValueSatisfying(text -> assertThat(text).contains("Пришлите теги"));
        assertThat(step2).hasValueSatisfying(text -> assertThat(text).contains("Пришлите фильтры"));
        assertThat(step3).hasValueSatisfying(text -> assertThat(text).contains("Ссылка добавлена"));
    }
}
