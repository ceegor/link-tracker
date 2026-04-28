package backend.academy.linktracker.scrapper.infrastructure.repository.sql;

import backend.academy.linktracker.scrapper.domain.model.TrackedLink;
import backend.academy.linktracker.scrapper.domain.repository.SubscriptionRepository;
import java.net.URI;
import java.sql.Array;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "SQL", matchIfMissing = true)
public class SqlSubscriptionRepository implements SubscriptionRepository {

    private static final RowMapper<TrackedLink> TRACKED_LINK_ROW_MAPPER = (rs, rowNum) -> new TrackedLink(
            rs.getLong("link_id"),
            URI.create(rs.getString("url")),
            toStringList(rs.getArray("tags")),
            toStringList(rs.getArray("filters")));

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlSubscriptionRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean existsByChatIdAndLinkId(long chatId, long linkId) {
        Integer count = jdbcTemplate.queryForObject(
                """
            select count(*)
            from subscriptions
            where chat_id = :chatId
              and link_id = :linkId
            """, new MapSqlParameterSource().addValue("chatId", chatId).addValue("linkId", linkId), Integer.class);

        return count != null && count > 0;
    }

    @Override
    public long save(long chatId, long linkId) {
        Long id = jdbcTemplate.queryForObject(
                """
            insert into subscriptions(chat_id, link_id)
            values (:chatId, :linkId)
            returning id
            """, new MapSqlParameterSource().addValue("chatId", chatId).addValue("linkId", linkId), Long.class);

        if (id == null) {
            throw new IllegalStateException("Subscription id was not returned");
        }

        return id;
    }

    @Override
    public Optional<Long> findSubscriptionIdByChatIdAndLinkId(long chatId, long linkId) {
        try {
            Long id = jdbcTemplate.queryForObject(
                    """
                select id
                from subscriptions
                where chat_id = :chatId
                  and link_id = :linkId
                """, new MapSqlParameterSource().addValue("chatId", chatId).addValue("linkId", linkId), Long.class);

            return Optional.ofNullable(id);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public boolean deleteById(long subscriptionId) {
        int deleted = jdbcTemplate.update("""
            delete from subscriptions
            where id = :subscriptionId
            """, new MapSqlParameterSource("subscriptionId", subscriptionId));

        return deleted > 0;
    }

    @Override
    public long countByLinkId(long linkId) {
        Long count = jdbcTemplate.queryForObject("""
            select count(*)
            from subscriptions
            where link_id = :linkId
            """, new MapSqlParameterSource("linkId", linkId), Long.class);

        return count == null ? 0L : count;
    }

    @Override
    public List<TrackedLink> findTrackedLinksByChatId(long chatId) {
        return jdbcTemplate.query("""
            select
                l.id as link_id,
                l.url as url,
                coalesce(array_agg(distinct t.name) filter (where t.name is not null), '{}'::text[]) as tags,
                coalesce(array_agg(distinct f.name) filter (where f.name is not null), '{}'::text[]) as filters
            from subscriptions s
            join links l on l.id = s.link_id
            left join subscription_tags st on st.subscription_id = s.id
            left join tags t on t.id = st.tag_id
            left join subscription_filters sf on sf.subscription_id = s.id
            left join filters f on f.id = sf.filter_id
            where s.chat_id = :chatId
            group by s.id, l.id, l.url
            order by l.id
            """, new MapSqlParameterSource("chatId", chatId), TRACKED_LINK_ROW_MAPPER);
    }

    @Override
    public Optional<TrackedLink> findTrackedLinkByChatIdAndUrl(long chatId, URI url) {
        try {
            TrackedLink trackedLink = jdbcTemplate.queryForObject(
                    """
                select
                    l.id as link_id,
                    l.url as url,
                    coalesce(array_agg(distinct t.name) filter (where t.name is not null), '{}'::text[]) as tags,
                    coalesce(array_agg(distinct f.name) filter (where f.name is not null), '{}'::text[]) as filters
                from subscriptions s
                join links l on l.id = s.link_id
                left join subscription_tags st on st.subscription_id = s.id
                left join tags t on t.id = st.tag_id
                left join subscription_filters sf on sf.subscription_id = s.id
                left join filters f on f.id = sf.filter_id
                where s.chat_id = :chatId
                  and l.url = :url
                group by s.id, l.id, l.url
                """,
                    new MapSqlParameterSource().addValue("chatId", chatId).addValue("url", url.toString()),
                    TRACKED_LINK_ROW_MAPPER);

            return Optional.ofNullable(trackedLink);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<TrackedLink> findTrackedLinkByChatIdAndLinkId(long chatId, long linkId) {
        try {
            TrackedLink trackedLink = jdbcTemplate.queryForObject(
                    """
                select
                    l.id as link_id,
                    l.url as url,
                    coalesce(array_agg(distinct t.name) filter (where t.name is not null), '{}'::text[]) as tags,
                    coalesce(array_agg(distinct f.name) filter (where f.name is not null), '{}'::text[]) as filters
                from subscriptions s
                join links l on l.id = s.link_id
                left join subscription_tags st on st.subscription_id = s.id
                left join tags t on t.id = st.tag_id
                left join subscription_filters sf on sf.subscription_id = s.id
                left join filters f on f.id = sf.filter_id
                where s.chat_id = :chatId
                  and l.id = :linkId
                group by s.id, l.id, l.url
                """,
                    new MapSqlParameterSource().addValue("chatId", chatId).addValue("linkId", linkId),
                    TRACKED_LINK_ROW_MAPPER);

            return Optional.ofNullable(trackedLink);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public void replaceTagIds(long subscriptionId, List<Long> tagIds) {
        replaceIds("subscription_tags", "tag_id", subscriptionId, tagIds);
    }

    @Override
    public void replaceFilterIds(long subscriptionId, List<Long> filterIds) {
        replaceIds("subscription_filters", "filter_id", subscriptionId, filterIds);
    }

    private void replaceIds(String tableName, String columnName, long subscriptionId, List<Long> ids) {
        jdbcTemplate.update(
                "delete from " + tableName + " where subscription_id = :subscriptionId",
                new MapSqlParameterSource("subscriptionId", subscriptionId));

        if (ids == null || ids.isEmpty()) {
            return;
        }

        String sql = "insert into " + tableName + " (subscription_id, " + columnName + ") "
                + "values (:subscriptionId, :valueId) on conflict do nothing";

        SqlParameterSource[] batch = ids.stream()
                .map(id -> new MapSqlParameterSource()
                        .addValue("subscriptionId", subscriptionId)
                        .addValue("valueId", id))
                .toArray(SqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(sql, batch);
    }

    private static List<String> toStringList(Array array) throws SQLException {
        if (array == null) {
            return List.of();
        }

        Object raw = array.getArray();
        if (raw instanceof String[] values) {
            return List.of(values);
        }
        if (raw instanceof Object[] values) {
            return Arrays.stream(values).map(String::valueOf).toList();
        }

        return List.of();
    }
}
