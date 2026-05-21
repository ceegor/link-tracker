package backend.academy.linktracker.ai.configuration;

import com.example.notification.BotNotificationEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.errors.SerializationException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.util.backoff.FixedBackOff;

@Slf4j
@Configuration
public class KafkaConsumerConfiguration {

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, BotNotificationEvent> kafkaListenerContainerFactory(
            ConsumerFactory<String, BotNotificationEvent> consumerFactory,
            CommonErrorHandler aiAgentKafkaErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, BotNotificationEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(aiAgentKafkaErrorHandler);
        factory.getContainerProperties().setCheckDeserExWhenValueNull(true);
        factory.getContainerProperties().setCheckDeserExWhenKeyNull(true);

        return factory;
    }

    @Bean
    public CommonErrorHandler aiAgentKafkaErrorHandler() {
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
                (record, exception) -> log.warn(
                        "Failed to process raw update from Kafka topic={}, partition={}, offset={}",
                        record.topic(),
                        record.partition(),
                        record.offset(),
                        exception),
                new FixedBackOff(0L, 0L));

        errorHandler.addNotRetryableExceptions(
                DeserializationException.class, SerializationException.class, IllegalArgumentException.class);

        return errorHandler;
    }
}
