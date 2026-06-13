package backend.academy.linktracker.ai.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.ai.AiAgentApplication;
import backend.academy.linktracker.ai.TestcontainersConfiguration;
import backend.academy.linktracker.ai.summarization.Summarizer;
import com.example.notification.BotNotificationEvent;
import com.example.notification.NotificationEventType;
import com.example.notification.NotificationPriority;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.annotation.DirtiesContext;

@Tag("containers")
@DirtiesContext
@SpringBootTest(
        classes = AiAgentApplication.class,
        properties = {
            "app.ai-agent.kafka.input-topic=link.raw-updates",
            "app.ai-agent.kafka.output-topic=link.processed-updates",
            "app.ai-agent.filtering.stop-words[0]=spam",
            "app.ai-agent.filtering.excluded-authors[0]=bot-user",
            "app.ai-agent.filtering.min-length=10",
            "app.ai-agent.summarization.threshold=30",
            "app.ai-agent.summarization.openai.enabled=false",
            "app.ai-agent.grouping.window-ms=200",
            "app.ai-agent.prioritization.high-keywords[0]=critical",
            "app.ai-agent.prioritization.low-keywords[0]=minor",
            "app.ai-agent.prioritization.high-keywords[1]=urgent",
            "app.ai-agent.prioritization.low-keywords[1]=typo",
            "app.ai-agent.prioritization.low-keywords[2]=docs",
            "spring.kafka.consumer.group-id=link-tracker-ai-agent-test",
            "spring.kafka.consumer.auto-offset-reset=earliest",
            "spring.kafka.consumer.key-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.kafka.consumer.properties.spring.deserializer.key.delegate.class=org.apache.kafka.common.serialization.StringDeserializer",
            "spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=io.confluent.kafka.serializers.KafkaAvroDeserializer",
            "spring.kafka.consumer.properties.schema.registry.url=mock://ai-agent-it",
            "spring.kafka.consumer.properties.specific.avro.reader=true",
            "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
            "spring.kafka.producer.value-serializer=io.confluent.kafka.serializers.KafkaAvroSerializer",
            "spring.kafka.producer.properties.schema.registry.url=mock://ai-agent-it"
        })
@Import({TestcontainersConfiguration.class, AiAgentKafkaIntegrationTest.KafkaTestConfiguration.class})
public class AiAgentKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, BotNotificationEvent> kafkaTemplate;

    @Autowired
    private org.testcontainers.kafka.KafkaContainer kafkaContainer;

    @Test
    void aiAgent_whenMessageIsValid_publishesProcessedMessage() throws Exception {
        try (KafkaConsumer<String, BotNotificationEvent> consumer = outputConsumer()) {
            consumer.subscribe(List.of("link.processed-updates"));
            waitForAssignment(consumer);

            String eventId = UUID.randomUUID().toString();

            kafkaTemplate
                    .send("link.raw-updates", eventId, event("Valid link update text", "alice"))
                    .get();

            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                var records = consumer.poll(Duration.ofMillis(500));

                assertThat(records.records("link.processed-updates")).anySatisfy(record -> {
                    assertThat(record.key()).isEqualTo(eventId);
                    assertThat(record.value().getText()).isEqualTo("Valid link update text");
                    assertThat(record.value().getAuthor()).isEqualTo("alice");
                    assertThat(record.value().getPriority()).isEqualTo(NotificationPriority.MEDIUM);
                });
            });
        }
    }

    @Test
    void aiAgent_whenMessageContainsStopWord_doesNotPublishMessage() throws Exception {
        try (KafkaConsumer<String, BotNotificationEvent> consumer = outputConsumer()) {
            consumer.subscribe(List.of("link.processed-updates"));
            waitForAssignment(consumer);

            kafkaTemplate
                    .send(
                            "link.raw-updates",
                            UUID.randomUUID().toString(),
                            event("Valid text with spam marker", "alice"))
                    .get();

            await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(4)).untilAsserted(() -> {
                var records = consumer.poll(Duration.ofMillis(500));
                assertThat(records.records("link.processed-updates")).isEmpty();
            });
        }
    }

    @Test
    void aiAgent_whenMessageIsLong_summarizesBeforePublishing() throws Exception {
        try (KafkaConsumer<String, BotNotificationEvent> consumer = outputConsumer()) {
            consumer.subscribe(List.of("link.processed-updates"));
            waitForAssignment(consumer);

            kafkaTemplate
                    .send(
                            "link.raw-updates",
                            UUID.randomUUID().toString(),
                            event("This is a very long link update text", "alice"))
                    .get();

            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                var records = consumer.poll(Duration.ofMillis(500));

                assertThat(records.records("link.processed-updates"))
                        .anySatisfy(
                                record -> assertThat(record.value().getText()).isEqualTo("test summary"));
            });
        }
    }

    @Test
    void aiAgent_whenMessageHasInvalidFormat_doesNotCrash() throws Exception {
        try (KafkaProducer<String, byte[]> producer = invalidMessageProducer();
                KafkaConsumer<String, BotNotificationEvent> consumer = outputConsumer()) {
            consumer.subscribe(List.of("link.processed-updates"));
            waitForAssignment(consumer);

            producer.send(new ProducerRecord<>(
                            "link.raw-updates",
                            UUID.randomUUID().toString(),
                            "not-an-avro-message".getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                    .get();

            await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(4)).untilAsserted(() -> {
                var records = consumer.poll(Duration.ofMillis(500));
                assertThat(records.records("link.processed-updates")).isEmpty();
            });
        }
    }

    @Test
    void aiAgent_whenMessageContainsHighKeyword_publishesWithHighPriority() throws Exception {
        try (KafkaConsumer<String, BotNotificationEvent> consumer = outputConsumer()) {
            consumer.subscribe(List.of("link.processed-updates"));
            waitForAssignment(consumer);

            String eventId = UUID.randomUUID().toString();

            kafkaTemplate
                    .send("link.raw-updates", eventId, event("critical bug fix is ready", "alice"))
                    .get();

            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                var records = consumer.poll(Duration.ofMillis(500));

                assertThat(records.records("link.processed-updates")).anySatisfy(record -> {
                    assertThat(record.key()).isEqualTo(eventId);
                    assertThat(record.value().getPriority()).isEqualTo(NotificationPriority.HIGH);
                });
            });
        }
    }

    @Test
    void aiAgent_whenSeveralMessagesForSameChat_groupsAndPublishesOneMessage() throws Exception {
        try (KafkaConsumer<String, BotNotificationEvent> consumer = outputConsumer()) {
            consumer.subscribe(List.of("link.processed-updates"));
            waitForAssignment(consumer);

            long chatId = 9_001L;
            String firstText = "critical update for grouping";
            String secondText = "minor update for grouping";

            kafkaTemplate
                    .send("link.raw-updates", UUID.randomUUID().toString(), event(firstText, "alice", chatId))
                    .get();

            kafkaTemplate
                    .send("link.raw-updates", UUID.randomUUID().toString(), event(secondText, "alice", chatId))
                    .get();

            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                var records = consumer.poll(Duration.ofMillis(500));

                assertThat(records.records("link.processed-updates")).anySatisfy(record -> {
                    BotNotificationEvent event = record.value();

                    assertThat(event.getTgChatIds()).containsExactly(chatId);
                    assertThat(event.getPriority()).isEqualTo(NotificationPriority.HIGH);
                    assertThat(event.getText())
                            .isEqualTo(String.join(System.lineSeparator(), "1. " + firstText, "2. " + secondText));
                });
            });
        }
    }

    private KafkaConsumer<String, BotNotificationEvent> outputConsumer() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "ai-agent-output-test-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                io.confluent.kafka.serializers.KafkaAvroDeserializer.class);
        properties.put("schema.registry.url", "mock://ai-agent-it");
        properties.put("specific.avro.reader", true);

        return new KafkaConsumer<>(properties);
    }

    private KafkaProducer<String, byte[]> invalidMessageProducer() {
        Properties properties = new Properties();
        properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers());
        properties.put(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                org.apache.kafka.common.serialization.StringSerializer.class);
        properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);

        return new KafkaProducer<>(properties);
    }

    private static BotNotificationEvent event(String text, String author) {
        return event(text, author, 100L);
    }

    private static BotNotificationEvent event(String text, String author, long chatId) {
        return BotNotificationEvent.newBuilder()
                .setType(NotificationEventType.LINK_UPDATE)
                .setText(text)
                .setAuthor(author)
                .setTgChatIds(List.of(chatId))
                .setPriority(NotificationPriority.MEDIUM)
                .build();
    }

    private static void waitForAssignment(Consumer<?, ?> consumer) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            consumer.poll(Duration.ofMillis(100));
            assertThat(consumer.assignment()).isNotEmpty();
        });
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class KafkaTestConfiguration {

        @Bean
        @Primary
        Summarizer testSummarizer() {
            return text -> "test summary";
        }

        @Bean
        NewTopic rawUpdatesTopic() {
            return new NewTopic("link.raw-updates", 1, (short) 1);
        }

        @Bean
        NewTopic processedUpdatesTopic() {
            return new NewTopic("link.processed-updates", 1, (short) 1);
        }
    }
}
