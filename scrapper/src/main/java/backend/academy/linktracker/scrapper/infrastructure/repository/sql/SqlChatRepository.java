package backend.academy.linktracker.scrapper.infrastructure.repository.sql;

import backend.academy.linktracker.scrapper.domain.repository.ChatRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "SQL", matchIfMissing = true)
public class SqlChatRepository implements ChatRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlChatRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean existsById(long chatId) {
        Integer count = jdbcTemplate.queryForObject("""
            select count(*)
            from chats
            where id = :chatId
            """, new MapSqlParameterSource("chatId", chatId), Integer.class);

        return count != null && count > 0;
    }

    @Override
    public void save(long chatId) {
        jdbcTemplate.update("""
            insert into chats(id)
            values (:chatId)
            """, new MapSqlParameterSource("chatId", chatId));
    }

    @Override
    public void deleteById(long chatId) {
        jdbcTemplate.update("""
            delete from chats
            where id = :chatId
            """, new MapSqlParameterSource("chatId", chatId));
    }
}
