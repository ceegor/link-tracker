package backend.academy.linktracker.ai.summarization;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Slf4j
@RequiredArgsConstructor
public class OpenAiSummarizer implements SummarizationStrategy {

    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;
    private final AiAgentProperties.OpenAi properties;
    private RestClient restClient;

    @PostConstruct
    void initRestClient() {
        RestClient.Builder builder = restClientBuilder.baseUrl(properties.getBaseUrl());
        if (StringUtils.hasText(properties.getApiKey())) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey());
        }

        restClient = builder.build();
    }

    @Override
    public Optional<String> trySummarize(String text) {
        if (!properties.isEnabled() || !StringUtils.hasText(properties.getApiKey())) {
            return Optional.empty();
        }

        try {
            Map<String, Object> request = new LinkedHashMap<>();
            request.put("model", properties.getModel());
            request.put("instructions", """
                Summarize link update notifications.
                Return only the summary text.
                Keep important names, URLs, issue numbers, and technical details.
                Use Russian unless the source text is clearly in another language.
                """);
            request.put("input", text);

            String response = restClient
                    .post()
                    .uri("/v1/responses")
                    .body(request)
                    .retrieve()
                    .body(String.class);

            String summary = extractText(response);
            return StringUtils.hasText(summary) ? Optional.of(summary.strip()) : Optional.empty();
        } catch (RuntimeException exception) {
            log.warn("OpenAI summarization failed", exception);
            return Optional.empty();
        }
    }

    private String extractText(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);

            JsonNode outputText = root.path("output_text");
            if (outputText.isTextual() && StringUtils.hasText(outputText.asText())) {
                return outputText.asText();
            }

            for (JsonNode outputItem : root.path("output")) {
                for (JsonNode contentItem : outputItem.path("content")) {
                    if ("output_text".equals(contentItem.path("type").asText())) {
                        return contentItem.path("text").asText();
                    }
                }
            }

            return "";
        } catch (JsonProcessingException exception) {
            log.warn("Failed to parse OpenAI response", exception);
            return "";
        }
    }
}
