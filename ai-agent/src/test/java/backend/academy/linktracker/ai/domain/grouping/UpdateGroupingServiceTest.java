package backend.academy.linktracker.ai.domain.grouping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import backend.academy.linktracker.ai.kafka.ProcessedUpdatePublisher;
import com.example.notification.BotNotificationEvent;
import com.example.notification.NotificationEventType;
import com.example.notification.NotificationPriority;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class UpdateGroupingServiceTest {

    private final ProcessedUpdatePublisher publisher = org.mockito.Mockito.mock(ProcessedUpdatePublisher.class);
    private final UpdateGroupingService service = new UpdateGroupingService(publisher);

    @Test
    void flush_whenSeveralUpdatesForSameChat_groupsIntoOneMessage() {
        service.accept("key-1", event("First update", NotificationPriority.LOW, 100L));
        service.accept("key-2", event("Second update", NotificationPriority.HIGH, 100L));

        service.flush();

        ArgumentCaptor<BotNotificationEvent> eventCaptor = ArgumentCaptor.forClass(BotNotificationEvent.class);
        verify(publisher).publish(org.mockito.Mockito.eq("key-1"), eventCaptor.capture());

        BotNotificationEvent grouped = eventCaptor.getValue();

        assertThat(grouped.getTgChatIds()).containsExactly(100L);
        assertThat(grouped.getPriority()).isEqualTo(NotificationPriority.HIGH);
        assertThat(grouped.getText())
                .isEqualTo(String.join(System.lineSeparator(), "1. First update", "2. Second update"));
        verifyNoMoreInteractions(publisher);
    }

    @Test
    void flush_whenSingleUpdateForChat_publishesOriginalMessage() {
        BotNotificationEvent update = event("Single update", NotificationPriority.MEDIUM, 100L);

        service.accept("key-1", update);
        service.flush();

        verify(publisher).publish("key-1", update);
        verifyNoMoreInteractions(publisher);
    }

    @Test
    void accept_whenUpdateHasNoChatIds_publishesImmediately() {
        BotNotificationEvent update = BotNotificationEvent.newBuilder()
                .setType(NotificationEventType.LINK_UPDATE)
                .setText("No chat update")
                .setAuthor("alice")
                .setTgChatIds(List.of())
                .setPriority(NotificationPriority.MEDIUM)
                .build();

        service.accept("key-1", update);

        verify(publisher).publish("key-1", update);
        verifyNoMoreInteractions(publisher);
    }

    @Test
    void flush_whenSingleUpdateHasSeveralChatIds_publishesOneMessagePerChat() {
        BotNotificationEvent update = BotNotificationEvent.newBuilder()
                .setType(NotificationEventType.LINK_UPDATE)
                .setText("Shared update")
                .setAuthor("alice")
                .setTgChatIds(List.of(100L, 200L))
                .setPriority(NotificationPriority.MEDIUM)
                .build();

        service.accept("key-1", update);
        service.flush();

        ArgumentCaptor<BotNotificationEvent> eventCaptor = ArgumentCaptor.forClass(BotNotificationEvent.class);

        verify(publisher, times(2)).publish(org.mockito.Mockito.eq("key-1"), eventCaptor.capture());

        assertThat(eventCaptor.getAllValues())
                .extracting(BotNotificationEvent::getTgChatIds)
                .containsExactlyInAnyOrder(List.of(100L), List.of(200L));

        verifyNoMoreInteractions(publisher);
    }

    private static BotNotificationEvent event(String text, NotificationPriority priority, long chatId) {
        return BotNotificationEvent.newBuilder()
                .setType(NotificationEventType.LINK_UPDATE)
                .setText(text)
                .setAuthor("alice")
                .setTgChatIds(List.of(chatId))
                .setPriority(priority)
                .build();
    }
}
