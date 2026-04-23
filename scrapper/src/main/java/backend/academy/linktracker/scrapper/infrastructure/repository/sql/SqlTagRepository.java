package backend.academy.linktracker.scrapper.infrastructure.repository.sql;

import backend.academy.linktracker.scrapper.domain.model.Tag;
import backend.academy.linktracker.scrapper.domain.repository.TagRepository;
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
public class SqlTagRepository implements TagRepository {

    private static final RowMapper<Tag> TAG_ROW_MAPPER =
            (rs, rowNum) -> new Tag(rs.getLong("id"), rs.getString("name"));

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlTagRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Tag> findAllByChatId(long chatId) {
        return jdbcTemplate.query("""
            select id, name
            from tags
            where chat_id = :chatId
            order by id
            """, new MapSqlParameterSource("chatId", chatId), TAG_ROW_MAPPER);
    }

    @Override
    public Optional<Tag> findByIdAndChatId(long tagId, long chatId) {
        try {
            Tag tag = jdbcTemplate.queryForObject(
                    """
                select id, name
                from tags
                where id = :tagId
                  and chat_id = :chatId
                """,
                    new MapSqlParameterSource().addValue("tagId", tagId).addValue("chatId", chatId),
                    TAG_ROW_MAPPER);

            return Optional.ofNullable(tag);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<Tag> findByChatIdAndName(long chatId, String name) {
        try {
            Tag tag = jdbcTemplate.queryForObject(
                    """
                select id, name
                from tags
                where chat_id = :chatId
                  and name = :name
                """, new MapSqlParameterSource().addValue("chatId", chatId).addValue("name", name), TAG_ROW_MAPPER);

            return Optional.ofNullable(tag);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public boolean existsByChatIdAndName(long chatId, String name) {
        Integer count = jdbcTemplate.queryForObject(
                """
            select count(*)
            from tags
            where chat_id = :chatId
              and name = :name
            """, new MapSqlParameterSource().addValue("chatId", chatId).addValue("name", name), Integer.class);

        return count != null && count > 0;
    }

    @Override
    public Tag save(long chatId, String name) {
        return jdbcTemplate.queryForObject(
                """
            insert into tags(chat_id, name)
            values (:chatId, :name)
            returning id, name
            """, new MapSqlParameterSource().addValue("chatId", chatId).addValue("name", name), TAG_ROW_MAPPER);
    }

    @Override
    public Optional<Tag> updateName(long chatId, long tagId, String name) {
        try {
            Tag tag = jdbcTemplate.queryForObject(
                    """
                update tags
                set name = :name
                where id = :tagId
                  and chat_id = :chatId
                returning id, name
                """,
                    new MapSqlParameterSource()
                            .addValue("chatId", chatId)
                            .addValue("tagId", tagId)
                            .addValue("name", name),
                    TAG_ROW_MAPPER);

            return Optional.ofNullable(tag);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public List<Tag> findAllByChatIdAndNameIn(long chatId, Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }

        return jdbcTemplate.query(
                """
            select id, name
            from tags
            where chat_id = :chatId
              and name in (:names)
            order by id
            """, new MapSqlParameterSource().addValue("chatId", chatId).addValue("names", names), TAG_ROW_MAPPER);
    }

    @Override
    public List<Tag> findAllByChatIdAndIdIn(long chatId, Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        return jdbcTemplate.query(
                """
            select id, name
            from tags
            where chat_id = :chatId
              and id in (:ids)
            order by id
            """, new MapSqlParameterSource().addValue("chatId", chatId).addValue("ids", ids), TAG_ROW_MAPPER);
    }

    @Override
    public boolean deleteByIdAndChatId(long tagId, long chatId) {
        int deleted = jdbcTemplate.update(
                """
            delete from tags
            where id = :tagId
              and chat_id = :chatId
            """, new MapSqlParameterSource().addValue("tagId", tagId).addValue("chatId", chatId));

        return deleted > 0;
    }
}
