package backend.academy.linktracker.scrapper.e2e;

import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.BotApplication;
import backend.academy.linktracker.bot.telegram.TelegramSender;
import backend.academy.linktracker.scrapper.bot.KafkaNotificationPublisher;
import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.bot.dto.NotificationType;
import java.time.Duration;
import java.util.List;
import org.apache.kafka.clients.admin.NewTopic;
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
            "spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer",
            "spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.kafka.consumer.properties.spring.json.use.type.headers=false",
            "spring.kafka.consumer.properties.spring.json.value.default.type=backend.academy.linktracker.bot.api.dto.BotNotification",
            "spring.kafka.consumer.properties.spring.json.trusted.packages=backend.academy.linktracker.bot.api.dto",
            "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
            "spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer",
            "spring.kafka.producer.properties.spring.json.add.type.headers=false",
            "spring.autoconfigure.exclude="
                    + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
                    + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
                    + "org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration"
        })
@Import(KafkaNotificationE2ETest.KafkaTopicConfiguration.class)
public class KafkaNotificationE2ETest {

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"));

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @Autowired
    private KafkaTemplate<String, BotNotification> kafkaTemplate;

    @MockitoBean
    private TelegramSender telegramSender;

    @Test
    void scrapperKafkaPublisher_deliversNotificationToBotConsumer() {
        KafkaNotificationPublisher publisher = new KafkaNotificationPublisher(kafkaTemplate, "link-updates");

        publisher.publish(new BotNotification(NotificationType.LINK_UPDATE, "Update through Kafka", List.of(100L)));

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> verify(telegramSender).sendMessage(eq(100L), contains("Update through Kafka")));
    }

    @SpringBootConfiguration
    static class KafkaTopicConfiguration {

        @Bean
        NewTopic linkUpdatesTopic() {
            return new NewTopic("link-updates", 1, (short) 1);
        }
    }
}
