package backend.academy.linktracker.scrapper.bot.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.bot.dto.NotificationType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(
        properties = {
            "app.scheduler.enabled=false",
            "app.outbox.enabled=false",
            "app.bot.transport=KAFKA",
            "spring.liquibase.change-log=file:../migrations/master.xml"
        })
@Import({TestcontainersConfiguration.class})
class SqlNotificationOutboxRepositoryIntegrationTest {

    @Autowired
    private NotificationOutboxRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetState() {
        jdbcTemplate.execute("truncate table notification_outbox");
    }

    @Test
    void saveAndLockBatch_returnsStoredNotificationAndMarksProcessing() {
        BotNotification notification =
                new BotNotification(NotificationType.LINK_UPDATE, "Outbox update", "alice", List.of(100L, 200L));

        UUID id = repository.save(notification);

        List<NotificationOutboxEntry> entries = repository.lockBatch(10, 3);

        assertThat(entries).hasSize(1);

        NotificationOutboxEntry entry = entries.getFirst();
        assertThat(entry.id()).isEqualTo(id);
        assertThat(entry.notification().type()).isEqualTo(NotificationType.LINK_UPDATE);
        assertThat(entry.notification().text()).isEqualTo("Outbox update");
        assertThat(entry.notification().author()).isEqualTo("alice");
        assertThat(entry.notification().tgChatIds()).containsExactly(100L, 200L);
        assertThat(entry.status()).isEqualTo(NotificationOutboxStatus.PROCESSING);
        assertThat(entry.attemtps()).isEqualTo(1);

        Integer attempts = jdbcTemplate.queryForObject(
                "select attempts from notification_outbox where id = ?::uuid", Integer.class, id.toString());

        String status = jdbcTemplate.queryForObject(
                "select status from notification_outbox where id = ?::uuid", String.class, id.toString());

        assertThat(attempts).isEqualTo(1);
        assertThat(status).isEqualTo("PROCESSING");
    }

    @Test
    void markSent_marksEntryAsSent() {
        UUID id = repository.save(new BotNotification(NotificationType.LINK_UPDATE, "Sent update", List.of(100L)));

        repository.lockBatch(10, 3);
        repository.markSent(id);

        String status = jdbcTemplate.queryForObject(
                "select status from notification_outbox where id = ?::uuid", String.class, id.toString());

        String lastError = jdbcTemplate.queryForObject(
                "select last_error from notification_outbox where id = ?::uuid", String.class, id.toString());

        assertThat(status).isEqualTo("SENT");
        assertThat(lastError).isNull();
    }

    @Test
    void markFailed_beforeAttemptsExhausted_returnsEntryToNew() {
        UUID id = repository.save(new BotNotification(NotificationType.LINK_UPDATE, "Retry update", List.of(100L)));

        repository.lockBatch(10, 3);
        repository.markFailed(id, "Kafka is down", 3);

        String status = jdbcTemplate.queryForObject(
                "select status from notification_outbox where id = ?::uuid", String.class, id.toString());

        String lastError = jdbcTemplate.queryForObject(
                "select last_error from notification_outbox where id = ?::uuid", String.class, id.toString());

        assertThat(status).isEqualTo("NEW");
        assertThat(lastError).isEqualTo("Kafka is down");
    }

    @Test
    void markFailed_whenAttemptsExhausted_marksEntryAsFailed() {
        UUID id = repository.save(new BotNotification(NotificationType.LINK_UPDATE, "Failed update", List.of(100L)));

        repository.lockBatch(10, 1);
        repository.markFailed(id, "Kafka is still down", 1);

        String status = jdbcTemplate.queryForObject(
                "select status from notification_outbox where id = ?::uuid", String.class, id.toString());

        String lastError = jdbcTemplate.queryForObject(
                "select last_error from notification_outbox where id = ?::uuid", String.class, id.toString());

        assertThat(status).isEqualTo("FAILED");
        assertThat(lastError).isEqualTo("Kafka is still down");
    }
}
