package backend.academy.linktracker.ai.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.ai-agent")
@Validated
@Getter
@Setter
@NoArgsConstructor
public class AiAgentProperties {

    @Valid
    private Kafka kafka = new Kafka();

    @Valid
    private Filtering filtering = new Filtering();

    @Valid
    private Summarization summarization = new Summarization();

    @Valid
    private Prioritization prioritization = new Prioritization();

    @Valid
    private Grouping grouping = new Grouping();

    @Getter
    @Setter
    public static class Kafka {
        @NotBlank
        private String inputTopic = "link.raw-updates";

        @NotBlank
        private String outputTopic = "link.processed-updates";
    }

    @Getter
    @Setter
    public static class Filtering {
        private List<String> stopWords = new ArrayList<>();
        private List<String> excludedAuthors = new ArrayList<>();

        @Min(0)
        private int minLength = 20;
    }

    @Getter
    @Setter
    public static class Summarization {
        @Min(0)
        private int threshold = 500;

        @Valid
        private OpenAi openAi = new OpenAi();
    }

    @Getter
    @Setter
    public static class Prioritization {
        private List<String> highKeywords = new ArrayList<>();
        private List<String> lowKeywords = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Grouping {

        @Min(1)
        private long windowMs = 30_000;
    }

    @Getter
    @Setter
    public static class OpenAi {
        private boolean enabled = true;
        private String apiKey = "";

        @NotBlank
        private String model = "gpt-4o-mini";

        @NotBlank
        private String baseUrl = "https://api.openai.com";
    }
}
