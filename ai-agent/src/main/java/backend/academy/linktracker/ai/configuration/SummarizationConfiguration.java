package backend.academy.linktracker.ai.configuration;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.summarization.ChainSummarizer;
import backend.academy.linktracker.ai.summarization.OpenAiSummarizer;
import backend.academy.linktracker.ai.summarization.SummarizationStrategy;
import backend.academy.linktracker.ai.summarization.Summarizer;
import backend.academy.linktracker.ai.summarization.TruncatingSummarizer;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.web.client.RestClient;

@Configuration
public class SummarizationConfiguration {

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    @Bean
    public Summarizer summarizer(List<SummarizationStrategy> strategies) {
        return new ChainSummarizer(strategies);
    }

    @Bean
    @Order(0)
    public SummarizationStrategy openAiSummarizer(
            RestClient.Builder restClientBuilder, ObjectMapper objectMapper, AiAgentProperties properties) {
        return new OpenAiSummarizer(
                restClientBuilder, objectMapper, properties.getSummarization().getOpenAi());
    }

    @Bean
    @Order(100)
    public SummarizationStrategy truncatingSummarizer(AiAgentProperties properties) {
        return new TruncatingSummarizer(properties.getSummarization().getThreshold());
    }
}
