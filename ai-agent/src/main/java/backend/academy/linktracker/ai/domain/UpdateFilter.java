package backend.academy.linktracker.ai.domain;

import backend.academy.linktracker.ai.domain.filter.UpdateFilterRule;
import com.example.notification.BotNotificationEvent;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UpdateFilter {
    private final List<UpdateFilterRule> rules;

    public boolean shouldPass(BotNotificationEvent event) {
        return rules.stream().allMatch(rule -> rule.shouldPass(event));
    }
}
