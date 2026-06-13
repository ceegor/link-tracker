package backend.academy.linktracker.ai.domain;

import backend.academy.linktracker.ai.domain.filter.UpdateFilterRule;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.BotNotificationEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@Order(0)
@RequiredArgsConstructor
public class MinLengthUpdateFilterRule implements UpdateFilterRule {
    private final AiAgentProperties properties;

    @Override
    public boolean shouldPass(BotNotificationEvent event) {
        String text = event.getText();
        return StringUtils.hasText(text)
                && text.strip().length() >= properties.getFiltering().getMinLength();
    }
}
