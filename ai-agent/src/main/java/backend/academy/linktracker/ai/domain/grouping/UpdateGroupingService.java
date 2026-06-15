package backend.academy.linktracker.ai.domain.grouping;

import backend.academy.linktracker.ai.kafka.ProcessedUpdatePublisher;
import com.example.notification.BotNotificationEvent;
import com.example.notification.NotificationPriority;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UpdateGroupingService {

    private final ProcessedUpdatePublisher publisher;
    private final Object bufferLock = new Object();
    private final Map<Long, List<BufferedUpdate>> bufferedByChatId = new HashMap<>();

    public void accept(String key, BotNotificationEvent event) {
        if (event.getTgChatIds() == null || event.getTgChatIds().isEmpty()) {
            publisher.publish(key, event);
            return;
        }

        BufferedUpdate update = new BufferedUpdate(key, event);

        synchronized (bufferLock) {
            for (Long chatId : event.getTgChatIds()) {
                bufferedByChatId
                        .computeIfAbsent(chatId, ignored -> new ArrayList<>())
                        .add(update);
            }
        }
    }

    @Scheduled(fixedDelayString = "${app.ai-agent.grouping.window-ms:30000}")
    public void flush() {
        Map<Long, List<BufferedUpdate>> snapshot = new HashMap<>();

        synchronized (bufferLock) {
            bufferedByChatId.forEach((chatId, updates) -> snapshot.put(chatId, List.copyOf(updates)));
            bufferedByChatId.clear();
        }

        snapshot.forEach(this::publishGroup);
    }

    private void publishGroup(Long chatId, List<BufferedUpdate> updates) {
        if (updates.isEmpty()) {
            return;
        }

        if (updates.size() == 1) {
            BufferedUpdate update = updates.getFirst();
            BotNotificationEvent singleChatEvent = BotNotificationEvent.newBuilder(update.event())
                    .setTgChatIds(List.of(chatId))
                    .build();

            publisher.publish(update.key(), singleChatEvent);
            return;
        }

        BotNotificationEvent first = updates.getFirst().event();

        BotNotificationEvent grouped = BotNotificationEvent.newBuilder(first)
                .setText(groupedText(updates))
                .setPriority(maxPriority(updates))
                .setTgChatIds(List.of(chatId))
                .build();

        publisher.publish(updates.getFirst().key(), grouped);
    }

    private static String groupedText(List<BufferedUpdate> updates) {
        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < updates.size(); i++) {
            builder.append(i + 1).append(". ").append(updates.get(i).event().getText());

            if (i + 1 < updates.size()) {
                builder.append(System.lineSeparator());
            }
        }

        return builder.toString();
    }

    private static NotificationPriority maxPriority(List<BufferedUpdate> updates) {
        return updates.stream()
                .map(update -> update.event().getPriority())
                .max(Comparator.comparingInt(UpdateGroupingService::priorityRank))
                .orElse(NotificationPriority.MEDIUM);
    }

    private static int priorityRank(NotificationPriority priority) {
        return switch (priority) {
            case HIGH -> 3;
            case MEDIUM -> 2;
            case LOW -> 1;
        };
    }

    private record BufferedUpdate(String key, BotNotificationEvent event) {}
}
