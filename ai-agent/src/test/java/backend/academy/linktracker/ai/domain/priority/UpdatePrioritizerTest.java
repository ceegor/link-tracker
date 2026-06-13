package backend.academy.linktracker.ai.domain.priority;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.NotificationPriority;
import java.util.List;
import org.junit.jupiter.api.Test;

public class UpdatePrioritizerTest {

    private final AiAgentProperties properties = properties();
    private final UpdatePrioritizer prioritizer = new UpdatePrioritizer(properties);

    @Test
    void prioritize_whenTextContainsHighKeyword_returnsHigh() {
        assertThat(prioritizer.prioritize("critical bug fix is ready")).isEqualTo(NotificationPriority.HIGH);
    }

    @Test
    void prioritize_whenTextContainsNoKeyword_returnsMedium() {
        assertThat(prioritizer.prioritize("regular feature update")).isEqualTo(NotificationPriority.MEDIUM);
    }

    @Test
    void prioritize_whenTextContainsLowKeyword_returnsLow() {
        assertThat(prioritizer.prioritize("fix typo in readme")).isEqualTo(NotificationPriority.LOW);
    }

    @Test
    void prioritize_whenTextContainsHighAndLowKeywords_returnsHigh() {
        assertThat(prioritizer.prioritize("critical typo fix")).isEqualTo(NotificationPriority.HIGH);
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getPrioritization().setHighKeywords(List.of("critical", "urgent", "breaking", "security"));
        properties.getPrioritization().setLowKeywords(List.of("minor", "typo", "chore", "docs"));
        return properties;
    }
}
