package backend.academy.linktracker.bot.command.impl;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.command.CommandContext;
import backend.academy.linktracker.bot.conversation.ConversationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TrackCommandTest {

    private ConversationService conversationService;
    private TrackCommand trackCommand;

    @BeforeEach
    void setUp() {
        conversationService = new ConversationService();
        trackCommand = new TrackCommand(conversationService);
    }

    @Test
    void startsTrackConversation() {
        String result = trackCommand.handle(new CommandContext(1L, 10L, "/track", ""));

        assertThat(result).isEqualTo("Пришлите ссылку для отслеживания.");
        assertThat(conversationService.get(1L)).isInstanceOf(ConversationService.TrackSession.class);
    }
}
