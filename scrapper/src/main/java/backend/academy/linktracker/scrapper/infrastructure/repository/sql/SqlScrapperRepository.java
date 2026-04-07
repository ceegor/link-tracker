package backend.academy.linktracker.scrapper.infrastructure.repository.sql;

import backend.academy.linktracker.scrapper.domain.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.InvalidTagAssignmentException;
import backend.academy.linktracker.scrapper.domain.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.scrapper.domain.exception.LinkNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.TagAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.TagNotFoundException;
import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
import backend.academy.linktracker.scrapper.domain.model.Tag;
import backend.academy.linktracker.scrapper.domain.model.TrackedLink;
import backend.academy.linktracker.scrapper.domain.repository.ScrapperRepository;
import backend.academy.linktracker.scrapper.util.RepositorySanitizers;
import backend.academy.linktracker.scrapper.util.UriNormalizer;
import java.net.URI;
import java.sql.Array;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "SQL", matchIfMissing = true)
public class SqlScrapperRepository implements ScrapperRepository {

    private static final RowMapper<TrackedLink> TRACKED_LINK_ROW_MAPPER = (rs, rowNum) -> new TrackedLink(
            rs.getLong("link_id"),
            URI.create(rs.getString("url")),
            toStringList(rs.getArray("tags")),
            toStringList(rs.getArray("filters")));

    private static final RowMapper<MonitoredLink> MONITORED_LINK_ROW_MAPPER = (rs, rowNum) -> new MonitoredLink(
            rs.getLong("id"),
            URI.create(rs.getString("url")),
            toLongList(rs.getArray("chat_ids")),
            rs.getTimestamp("last_updated_at") == null
                    ? null
                    : rs.getTimestamp("last_updated_at").toInstant());

    private static final RowMapper<Tag> TAG_ROW_MAPPER =
            (rs, rowNum) -> new Tag(rs.getLong("id"), rs.getString("name"));

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlScrapperRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void registerChat(long chatId) {
        String sql = """
            insert into chats(id)
            values (:chatId)
            """;

        try {
            jdbcTemplate.update(sql, new MapSqlParameterSource("chatId", chatId));
        } catch (DuplicateKeyException e) {
            throw new ChatAlreadyExistsException(chatId);
        }
    }

    @Override
    @Transactional
    public void deleteChat(long chatId) {
        String sql = """
            delete from chats
            where id = :chatId
            """;

        int deleted = jdbcTemplate.update(sql, new MapSqlParameterSource("chatId", chatId));
        if (deleted == 0) {
            throw new ChatNotFoundException(chatId);
        }
    }

    @Override
    public List<TrackedLink> getLinks(long chatId) {
        ensureChatExists(chatId);

        String sql = """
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
            """;

        return jdbcTemplate.query(sql, new MapSqlParameterSource("chatId", chatId), TRACKED_LINK_ROW_MAPPER);
    }

    @Override
    @Transactional
    public TrackedLink addLink(long chatId, URI link, List<String> tags, List<String> filters) {
        ensureChatExists(chatId);

        URI normalized = UriNormalizer.normalize(link);
        List<String> safeTags = sanitizeNames(tags);
        List<String> safeFilters = sanitizeNames(filters);

        insertLinkIfAbsent(normalized);
        long linkId = findRequiredLinkIdByUrl(normalized);

        String insertSubscriptionSql = """
            insert into subscriptions(chat_id, link_id)
            values (:chatId, :linkId)
            """;

        try {
            jdbcTemplate.update(
                    insertSubscriptionSql,
                    new MapSqlParameterSource().addValue("chatId", chatId).addValue("linkId", linkId));
        } catch (DuplicateKeyException e) {
            throw new LinkAlreadyTrackedException(chatId, normalized);
        }

        long subscriptionId = findRequiredSubscriptionId(chatId, linkId);

        List<Long> tagIds = upsertChatTagsAndLoadIds(chatId, safeTags);
        bindNamesToSubscription("subscription_tags", "tag_id", subscriptionId, tagIds);

        List<Long> filterIds = upsertNamesAndLoadIds("filters", safeFilters);
        bindNamesToSubscription("subscription_filters", "filter_id", subscriptionId, filterIds);

        return loadTrackedLink(chatId, normalized);
    }

    @Override
    @Transactional
    public TrackedLink removeLink(long chatId, URI link) {
        ensureChatExists(chatId);

        URI normalized = UriNormalizer.normalize(link);
        TrackedLink trackedLink = loadTrackedLink(chatId, normalized);
        SubscriptionInfo subscriptionInfo = findRequiredSubscriptionInfo(chatId, normalized);

        String deleteSubscriptionSql = """
            delete from subscriptions
            where id = :subscriptionId
            """;

        jdbcTemplate.update(
                deleteSubscriptionSql, new MapSqlParameterSource("subscriptionId", subscriptionInfo.subscriptionId()));

        String deleteOrphanLinkSql = """
            delete from links
            where id = :linkId
                and not exists (
                    select 1
                    from subscriptions s
                    where s.link_id = :linkId
                )
            """;

        jdbcTemplate.update(deleteOrphanLinkSql, new MapSqlParameterSource("linkId", subscriptionInfo.linkId()));

        return trackedLink;
    }

    @Override
    public Collection<MonitoredLink> findAllMonitoredLinks() {
        String sql = """
            select
            l.id,
            l.url,
            l.last_updated_at,
            array_agg(s.chat_id order by s.chat_id) as chat_ids
            from links l
            join subscriptions s on s.link_id = l.id
            group by l.id, l.url, l.last_updated_at
            order by l.id
            """;

        return jdbcTemplate.query(sql, MONITORED_LINK_ROW_MAPPER);
    }

    @Override
    @Transactional
    public void updateLastUpdated(long linkId, Instant lastUpdated) {
        String sql = """
            update links
            set last_updated_at = :lastUpdated
            where id = :linkId
            """;

        int updated = jdbcTemplate.update(
                sql,
                new MapSqlParameterSource()
                        .addValue("linkId", linkId)
                        .addValue("lastUpdated", Timestamp.from(lastUpdated)));

        if (updated == 0) {
            throw new IllegalArgumentException("Link not found: " + linkId);
        }
    }

    @Override
    @Transactional
    public void clear() {
        String sql = """
            truncate table subscription_filters,
                           subscription_tags,
                           subscriptions,
                           filters,
                           tags,
                           links,
                           chats
            restart identity cascade
            """;

        jdbcTemplate.getJdbcTemplate().execute(sql);
    }

    @Override
    public List<Tag> getTags(long chatId) {
        ensureChatExists(chatId);

        String sql = """
            select id, name
            from tags
            where chat_id = :chatId
            order by id
            """;

        return jdbcTemplate.query(sql, new MapSqlParameterSource("chatId", chatId), TAG_ROW_MAPPER);
    }

    @Override
    @Transactional
    public Tag createTag(long chatId, String name) {
        ensureChatExists(chatId);
        String safeName = RepositorySanitizers.sanitizeName(name);

        String sql = """
        insert into tags(chat_id, name)
        values (:chatId, :name)
        returning id, name
        """;

        try {
            return jdbcTemplate.queryForObject(
                    sql,
                    new MapSqlParameterSource().addValue("chatId", chatId).addValue("name", safeName),
                    TAG_ROW_MAPPER);
        } catch (DuplicateKeyException e) {
            throw new TagAlreadyExistsException(chatId, safeName);
        }
    }

    @Override
    @Transactional
    public Tag renameTag(long chatId, long tagId, String newName) {
        ensureChatExists(chatId);
        String safeName = RepositorySanitizers.sanitizeName(newName);

        String sql = """
        update tags
        set name = :name
        where id = :tagId
          and chat_id = :chatId
        returning id, name
        """;

        try {
            Tag updated = jdbcTemplate.queryForObject(
                    sql,
                    new MapSqlParameterSource()
                            .addValue("chatId", chatId)
                            .addValue("tagId", tagId)
                            .addValue("name", safeName),
                    TAG_ROW_MAPPER);

            if (updated == null) {
                throw new TagNotFoundException(chatId, tagId);
            }
            return updated;
        } catch (DuplicateKeyException e) {
            throw new TagAlreadyExistsException(chatId, safeName);
        } catch (EmptyResultDataAccessException e) {
            throw new TagNotFoundException(chatId, tagId);
        }
    }

    @Override
    @Transactional
    public void deleteTag(long chatId, long tagId) {
        ensureChatExists(chatId);

        String sql = """
        delete from tags
        where id = :tagId
          and chat_id = :chatId
        """;

        int deleted = jdbcTemplate.update(
                sql, new MapSqlParameterSource().addValue("chatId", chatId).addValue("tagId", tagId));

        if (deleted == 0) {
            throw new TagNotFoundException(chatId, tagId);
        }
    }

    @Override
    @Transactional
    public TrackedLink replaceTags(long chatId, long linkId, List<Long> tagIds) {
        ensureChatExists(chatId);

        long subscriptionId = findRequiredSubscriptionId(chatId, linkId);
        List<Long> safeTagIds = RepositorySanitizers.sanitizeIds(tagIds);
        validateTagsBelongToChat(chatId, safeTagIds);

        String deleteSql = """
        delete from subscription_tags
        where subscription_id = :subscriptionId
        """;

        jdbcTemplate.update(deleteSql, new MapSqlParameterSource("subscriptionId", subscriptionId));

        bindNamesToSubscription("subscription_tags", "tag_id", subscriptionId, safeTagIds);

        return loadTrackedLinkByLinkId(chatId, linkId);
    }

    private void ensureChatExists(long chatId) {
        String sql = """
            select 1
            from chats
            where id = :chatId
            """;

        try {
            jdbcTemplate.queryForObject(sql, new MapSqlParameterSource("chatId", chatId), Integer.class);
        } catch (EmptyResultDataAccessException e) {
            throw new ChatNotFoundException(chatId);
        }
    }

    private void insertLinkIfAbsent(URI url) {
        String sql = """
            insert into links(url)
            values (:url)
            on conflict (url) do nothing
            """;

        jdbcTemplate.update(sql, new MapSqlParameterSource("url", url.toString()));
    }

    private long findRequiredLinkIdByUrl(URI url) {
        String sql = """
            select id
            from links
            where url = :url
            """;

        try {
            Long id = jdbcTemplate.queryForObject(sql, new MapSqlParameterSource("url", url.toString()), Long.class);
            if (id == null) {
                throw new IllegalStateException("Link id not found for url: " + url);
            }
            return id;
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalStateException("Link id not found for url: " + url, e);
        }
    }

    private SubscriptionInfo findRequiredSubscriptionInfo(long chatId, URI url) {
        String sql = """
            select
                s.id as subscription_id,
                l.id as link_id
            from subscriptions s
            join links l on l.id = s.link_id
            where s.chat_id = :chatId
              and l.url = :url
            """;

        try {
            return jdbcTemplate.queryForObject(
                    sql,
                    new MapSqlParameterSource().addValue("chatId", chatId).addValue("url", url.toString()),
                    (rs, rowNum) -> new SubscriptionInfo(rs.getLong("subscription_id"), rs.getLong("link_id")));
        } catch (EmptyResultDataAccessException e) {
            throw new LinkNotFoundException(chatId, url);
        }
    }

    private TrackedLink loadTrackedLink(long chatId, URI url) {
        String sql = """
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
            """;

        try {
            return jdbcTemplate.queryForObject(
                    sql,
                    new MapSqlParameterSource().addValue("chatId", chatId).addValue("url", url.toString()),
                    TRACKED_LINK_ROW_MAPPER);
        } catch (EmptyResultDataAccessException e) {
            throw new LinkNotFoundException(chatId, url);
        }
    }

    private List<Long> upsertNamesAndLoadIds(String tableName, List<String> names) {
        if (names.isEmpty()) {
            return List.of();
        }

        String insertSql = "insert into " + tableName + " (name) values (:name) on conflict (name) do nothing";

        SqlParameterSource[] batch = names.stream()
                .map(name -> new MapSqlParameterSource("name", name))
                .toArray(SqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(insertSql, batch);

        String selectSql = "select id from " + tableName + " where name in (:names) order by id";

        return jdbcTemplate.query(
                selectSql, new MapSqlParameterSource("names", names), (rs, rowNum) -> rs.getLong("id"));
    }

    private void bindNamesToSubscription(
            String joinTableName, String foreignKeyColumn, long subscriptionId, List<Long> valueIds) {
        if (valueIds.isEmpty()) {
            return;
        }

        String sql = "insert into " + joinTableName
                + " (subscription_id, " + foreignKeyColumn + ") "
                + "values (:subscriptionId, :valueId) on conflict do nothing";

        SqlParameterSource[] batch = valueIds.stream()
                .map(valueId -> new MapSqlParameterSource()
                        .addValue("subscriptionId", subscriptionId)
                        .addValue("valueId", valueId))
                .toArray(SqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(sql, batch);
    }

    private static List<String> sanitizeNames(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        return values.stream()
                .filter(val -> val != null && !val.isBlank())
                .map(String::trim)
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new), List::copyOf));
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

    private List<Long> upsertChatTagsAndLoadIds(long chatId, List<String> names) {
        if (names.isEmpty()) {
            return List.of();
        }

        String insertSql = """
        insert into tags(chat_id, name)
        values (:chatId, :name)
        on conflict (chat_id, name) do nothing
        """;

        SqlParameterSource[] batch = names.stream()
                .map(name ->
                        new MapSqlParameterSource().addValue("chatId", chatId).addValue("name", name))
                .toArray(SqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(insertSql, batch);

        String selectSql = """
        select id
        from tags
        where chat_id = :chatId
          and name in (:names)
        order by id
        """;

        return jdbcTemplate.query(
                selectSql,
                new MapSqlParameterSource().addValue("chatId", chatId).addValue("names", names),
                (rs, rowNum) -> rs.getLong("id"));
    }

    private void validateTagsBelongToChat(long chatId, List<Long> tagIds) {
        if (tagIds.isEmpty()) {
            return;
        }

        String sql = """
        select count(*)
        from tags
        where chat_id = :chatId
          and id in (:tagIds)
        """;

        Integer count = jdbcTemplate.queryForObject(
                sql, new MapSqlParameterSource().addValue("chatId", chatId).addValue("tagIds", tagIds), Integer.class);

        if (count == null || count != tagIds.size()) {
            throw new InvalidTagAssignmentException(chatId, tagIds);
        }
    }

    private long findRequiredSubscriptionId(long chatId, long linkId) {
        String sql = """
        select id
        from subscriptions
        where chat_id = :chatId
          and link_id = :linkId
        """;

        try {
            Long id = jdbcTemplate.queryForObject(
                    sql, new MapSqlParameterSource().addValue("chatId", chatId).addValue("linkId", linkId), Long.class);

            if (id == null) {
                throw new IllegalArgumentException(
                        "Subscription not found for chatId=" + chatId + ", linkId=" + linkId);
            }
            return id;
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("Subscription not found for chatId=" + chatId + ", linkId=" + linkId);
        }
    }

    private TrackedLink loadTrackedLinkByLinkId(long chatId, long linkId) {
        String sql = """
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
        """;

        try {
            return jdbcTemplate.queryForObject(
                    sql,
                    new MapSqlParameterSource().addValue("chatId", chatId).addValue("linkId", linkId),
                    TRACKED_LINK_ROW_MAPPER);
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("Link not found for chatId=" + chatId + ", linkId=" + linkId);
        }
    }

    private record SubscriptionInfo(long subscriptionId, long linkId) {}
}
