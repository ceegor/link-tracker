package backend.academy.linktracker.ai.domain.filter;

import com.example.notification.BotNotificationEvent;

public interface UpdateFilterRule {
    boolean shouldPass(BotNotificationEvent event);
}
