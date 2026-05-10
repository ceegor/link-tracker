package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.properties.KafkaNotificationProperties;
import com.example.notification.BotNotificationEvent;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import jakarta.validation.ConstraintViolationException;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@ConditionalOnProperty(
        prefix = "app.notifications.kafka",
        name = "consumer-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class KafkaConsumerErrorConfiguration {

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, BotNotificationEvent> kafkaListenerContainerFactory(
            ConsumerFactory<String, BotNotificationEvent> consumerFactory, CommonErrorHandler kafkaErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, BotNotificationEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        factory.getContainerProperties().setCheckDeserExWhenValueNull(true);
        factory.getContainerProperties().setCheckDeserExWhenKeyNull(true);

        return factory;
    }

    @Bean
    public CommonErrorHandler kafkaErrorHandler(
            KafkaNotificationProperties properties,
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
            @Value(
                            "${spring.kafka.consumer.properties.schema.registry.url:${spring.kafka.producer.properties.schema.registry.url:http://localhost:8085}}")
                    String schemaRegistryUrl) {
        KafkaTemplate<String, Object> dlqKafkaTemplate =
                new KafkaTemplate<>(dlqProducerFactory(bootstrapServers, schemaRegistryUrl));

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                dlqKafkaTemplate,
                (record, exception) -> new TopicPartition(properties.getDlqTopic(), record.partition()));

        FixedBackOff backOff = new FixedBackOff(properties.getRetryBackoff().toMillis(), properties.getRetryAttempts());

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(
                DeserializationException.class, ConstraintViolationException.class, IllegalArgumentException.class);

        return errorHandler;
    }

    private static ProducerFactory<String, Object> dlqProducerFactory(
            String bootstrapServers, String schemaRegistryUrl) {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put("schema.registry.url", schemaRegistryUrl);

        Map<Class<?>, org.apache.kafka.common.serialization.Serializer<?>> valueSerializers = Map.of(
                byte[].class, new ByteArraySerializer(),
                BotNotificationEvent.class, new KafkaAvroSerializer());

        DelegatingByTypeSerializer valueSerializer = new DelegatingByTypeSerializer(valueSerializers, true);

        return new DefaultKafkaProducerFactory<>(props, new StringSerializer(), valueSerializer);
    }
}
