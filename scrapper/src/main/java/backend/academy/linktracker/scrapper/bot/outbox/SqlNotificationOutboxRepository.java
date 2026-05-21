package backend.academy.linktracker.scrapper.bot.outbox;

import static backend.academy.linktracker.scrapper.util.SqlArrayUtils.toLongList;

import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.bot.dto.NotificationType;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class SqlNotificationOutboxRepository implements NotificationOutboxRepository {

    private static final RowMapper<NotificationOutboxEntry> ROW_MAPPER = (rs, rowNum) -> new NotificationOutboxEntry(
            UUID.fromString(rs.getString("id")),
            new BotNotification(
                    NotificationType.valueOf(rs.getString("notification_type")),
                    rs.getString("text"),
                    rs.getString("author"),
                    toLongList(rs.getArray("tg_chat_ids"))),
            NotificationOutboxStatus.valueOf(rs.getString("status")),
            rs.getInt("attempts"),
            rs.getString("last_error"),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant());

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlNotificationOutboxRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public UUID save(BotNotification notification) {
        UUID id = UUID.randomUUID();

        jdbcTemplate.update(
                """
            insert into notification_outbox(id, notification_type, text, author, tg_chat_ids)
            values (:id, :type, :text, :author, :tgChatIds)
            """,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("type", notification.type().name())
                        .addValue("text", notification.text())
                        .addValue("author", notification.author())
                        .addValue("tgChatIds", notification.tgChatIds().toArray(Long[]::new)));

        return id;
    }

    @Override
    @Transactional
    public List<NotificationOutboxEntry> lockBatch(int batchSize, int maxAttempts) {
        return jdbcTemplate.query(
                """
            update notification_outbox
            set status = 'PROCESSING',
                attempts = attempts + 1,
                updated_at = now()
            where id in (
                select id
                from notification_outbox
                where status in ('NEW', 'PROCESSING')
                  and attempts < :maxAttempts
                order by created_at
                limit :batchSize
                for update skip locked
            )
            returning id, notification_type, text, author, tg_chat_ids, status, attempts, last_error, created_at, updated_at
            """,
                new MapSqlParameterSource().addValue("batchSize", batchSize).addValue("maxAttempts", maxAttempts),
                ROW_MAPPER);
    }

    @Override
    public void markSent(UUID id) {
        jdbcTemplate.update("""
            update notification_outbox
            set status = 'SENT',
                last_error = null,
                updated_at = now()
            where id = :id
            """, new MapSqlParameterSource("id", id));
    }

    @Override
    public void markFailed(UUID id, String error, int maxAttempts) {
        jdbcTemplate.update(
                """
            update notification_outbox
            set status = case when attempts >= :maxAttempts then 'FAILED' else 'NEW' end,
                last_error = :error,
                updated_at = now()
            where id = :id
            """,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("error", error)
                        .addValue("maxAttempts", maxAttempts));
    }
}
