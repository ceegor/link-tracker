package backend.academy.linktracker.ai.configuration;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.summarization.OpenAiSummarizer;
import backend.academy.linktracker.ai.summarization.Summarizer;
import backend.academy.linktracker.ai.summarization.TruncatingSummarizer;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class SummarizationConfiguration {

    @Bean
    public Summarizer summarizer(
            AiAgentProperties properties, RestClient.Builder restClientBuilder, ObjectMapper objectMapper) {
        TruncatingSummarizer fallback =
                new TruncatingSummarizer(properties.getSummarization().getThreshold());

        return new OpenAiSummarizer(
                restClientBuilder, objectMapper, properties.getSummarization().getOpenAi(), fallback);
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }
}
