package backend.academy.linktracker.scrapper.infrastructure.repository.sql;

import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.repository.LinkRepository;
import java.net.URI;
import java.sql.Array;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "SQL", matchIfMissing = true)
public class SqlLinkRepository implements LinkRepository {

    private static final RowMapper<MonitoredLink> MONITORED_LINK_ROW_MAPPER = (rs, rowNum) -> new MonitoredLink(
            rs.getLong("id"),
            URI.create(rs.getString("url")),
            toLongList(rs.getArray("chat_ids")),
            rs.getTimestamp("last_updated_at") == null
                    ? null
                    : rs.getTimestamp("last_updated_at").toInstant());

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlLinkRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<Long> findIdByUrl(URI url) {
        try {
            Long id = jdbcTemplate.queryForObject("""
                select id
                from links
                where url = :url
                """, new MapSqlParameterSource("url", url.toString()), Long.class);

            return Optional.ofNullable(id);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public long save(URI url) {
        Long id = jdbcTemplate.queryForObject("""
            insert into links(url)
            values (:url)
            returning id
            """, new MapSqlParameterSource("url", url.toString()), Long.class);

        if (id == null) {
            throw new IllegalStateException("Link id was not returned");
        }

        return id;
    }

    @Override
    public void deleteById(long linkId) {
        jdbcTemplate.update("""
            delete from links
            where id = :linkId
            """, new MapSqlParameterSource("linkId", linkId));
    }

    @Override
    public boolean updateLastUpdated(long linkId, Instant lastUpdated) {
        int updated = jdbcTemplate.update(
                """
            update links
            set last_updated_at = :lastUpdated
            where id = :linkId
            """,
                new MapSqlParameterSource()
                        .addValue("linkId", linkId)
                        .addValue("lastUpdated", Timestamp.from(lastUpdated)));

        return updated > 0;
    }

    @Override
    public Collection<MonitoredLink> findAllMonitoredLinks() {
        return jdbcTemplate.query("""
            select
                l.id,
                l.url,
                l.last_updated_at,
                array_agg(s.chat_id order by s.chat_id) as chat_ids
            from links l
            join subscriptions s on s.link_id = l.id
            group by l.id, l.url, l.last_updated_at
            order by l.id
            """, MONITORED_LINK_ROW_MAPPER);
    }

    @Override
    public List<MonitoredLink> findMonitoredLinksBatch(long afterLinkId, int limit) {
        return jdbcTemplate.query(
                """
            select
                l.id,
                l.url,
                l.last_updated_at,
                array_agg(s.chat_id order by s.chat_id) as chat_ids
            from links l
            join subscriptions s on s.link_id = l.id
            where l.id in (
                select id
                from links
                where id > :afterLinkId
                order by id
                limit :limit
            )
            group by l.id, l.url, l.last_updated_at
            order by l.id
            """,
                new MapSqlParameterSource().addValue("afterLinkId", afterLinkId).addValue("limit", limit),
                MONITORED_LINK_ROW_MAPPER);
    }

    private static List<Long> toLongList(Array array) throws SQLException {
        if (array == null) {
            return List.of();
        }

        Object raw = array.getArray();
        if (raw instanceof Long[] values) {
            return List.of(values);
        }
        if (raw instanceof Integer[] values) {
            return Arrays.stream(values).map(Integer::longValue).toList();
        }
        if (raw instanceof Object[] values) {
            return Arrays.stream(values).map(val -> ((Number) val).longValue()).toList();
        }

        return List.of();
    }
}
