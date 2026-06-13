package backend.academy.linktracker.scrapper.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.BotApplication;
import backend.academy.linktracker.bot.telegram.TelegramSender;
import backend.academy.linktracker.scrapper.bot.BotNotificationAvroMapper;
import backend.academy.linktracker.scrapper.bot.KafkaNotificationSender;
import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.bot.dto.NotificationType;
import com.example.notification.BotNotificationEvent;
import com.example.notification.NotificationEventType;
import com.example.notification.NotificationPriority;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

@Tag("containers")
@Testcontainers
@DirtiesContext
@SpringBootTest(
        classes = BotApplication.class,
        properties = {
            "app.telegram.url=http://localhost/bot",
            "app.telegram.token=test-token",
            "app.telegram.polling-enabled=false",
            "app.telegram.commands-menu-enabled=false",
            "app.scrapper.base-url=http://localhost:8081",
            "app.scrapper.transport=HTTP",
            "app.notifications.kafka.consumer-enabled=true",
            "app.notifications.kafka.topic=link-updates",
            "spring.kafka.consumer.group-id=link-tracker-bot-e2e",
            "spring.kafka.consumer.auto-offset-reset=earliest",
            "app.notifications.kafka.dlq-topic=link-updates-dlq",
            "app.notifications.kafka.retry-attempts=1",
            "app.notifications.kafka.retry-backoff=100ms",
            "spring.kafka.consumer.key-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.kafka.consumer.properties.spring.deserializer.key.delegate.class=org.apache.kafka.common.serialization.StringDeserializer",
            "spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=io.confluent.kafka.serializers.KafkaAvroDeserializer",
            "spring.kafka.consumer.properties.schema.registry.url=mock://link-tracker-e2e",
            "spring.kafka.consumer.properties.specific.avro.reader=true",
            "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
            "spring.kafka.producer.value-serializer=io.confluent.kafka.serializers.KafkaAvroSerializer",
            "spring.kafka.producer.properties.schema.registry.url=mock://link-tracker-e2e",
            "spring.liquibase.change-log=classpath:/db/changelog/bot-master.xml"
        })
@Import(KafkaNotificationE2ETest.KafkaTopicConfiguration.class)
public class KafkaNotificationE2ETest {

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"));

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private KafkaTemplate<String, BotNotificationEvent> kafkaTemplate;

    @MockitoBean
    private TelegramSender telegramSender;

    @Test
    void scrapperKafkaPublisher_deliversNotificationToBotConsumer() {
        KafkaNotificationSender sender =
                new KafkaNotificationSender(kafkaTemplate, "link-updates", new BotNotificationAvroMapper());

        sender.publish(
                UUID.randomUUID(),
                new BotNotification(NotificationType.LINK_UPDATE, "Update through Kafka", List.of(100L)));

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> verify(telegramSender).sendMessage(eq(100L), contains("Update through Kafka")));
    }

    @Test
    void botConsumer_skipsAlreadyProcessedEvent() {
        KafkaNotificationSender sender =
                new KafkaNotificationSender(kafkaTemplate, "link-updates", new BotNotificationAvroMapper());

        UUID eventId = UUID.randomUUID();
        BotNotification notification =
                new BotNotification(NotificationType.LINK_UPDATE, "Idempotent update", List.of(101L));

        sender.publish(eventId, notification);
        sender.publish(eventId, notification);

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> verify(telegramSender).sendMessage(eq(101L), contains("Idempotent update")));

        verify(telegramSender, after(2_000).times(1)).sendMessage(eq(101L), contains("Idempotent update"));
    }

    @Test
    void botConsumer_sendsInvalidMessageToDlq() throws Exception {
        UUID eventId = UUID.randomUUID();

        try (KafkaConsumer<String, byte[]> dlqConsumer = createDlqConsumer()) {
            dlqConsumer.subscribe(List.of("link-updates-dlq"));

            kafkaTemplate
                    .send(
                            "link-updates",
                            eventId.toString(),
                            BotNotificationEvent.newBuilder()
                                    .setType(NotificationEventType.LINK_UPDATE)
                                    .setText("")
                                    .setTgChatIds(List.of(102L))
                                    .setPriority(NotificationPriority.MEDIUM)
                                    .build())
                    .get();

            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                var records = dlqConsumer.poll(Duration.ofMillis(500));
                assertThat(records.records("link-updates-dlq"))
                        .anySatisfy(record -> assertThat(record.key()).isEqualTo(eventId.toString()));
            });
        }
    }

    private static KafkaConsumer<String, byte[]> createDlqConsumer() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "link-tracker-dlq-test-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);

        return new KafkaConsumer<>(properties);
    }

    @SpringBootConfiguration
    static class KafkaTopicConfiguration {

        @Bean
        NewTopic linkUpdatesTopic() {
            return new NewTopic("link-updates", 1, (short) 1);
        }

        @Bean
        NewTopic linkUpdatesDlqTopic() {
            return new NewTopic("link-updates-dlq", 1, (short) 1);
        }
    }
}
