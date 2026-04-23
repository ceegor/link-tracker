package backend.academy.linktracker.scrapper.infrastructure.repository.sql;

import backend.academy.linktracker.scrapper.domain.repository.FilterRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "SQL", matchIfMissing = true)
public class SqlFilterRepository implements FilterRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlFilterRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<Long> findIdByName(String name) {
        try {
            Long id = jdbcTemplate.queryForObject("""
                select id
                from filters
                where name = :name
                """, new MapSqlParameterSource("name", name), Long.class);

            return Optional.ofNullable(id);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public List<Long> findIdsByNames(Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }

        return jdbcTemplate.query("""
            select id
            from filters
            where name in (:names)
            order by id
            """, new MapSqlParameterSource("names", names), (rs, rowNum) -> rs.getLong("id"));
    }

    @Override
    public long save(String name) {
        Long id = jdbcTemplate.queryForObject("""
            insert into filters(name)
            values (:name)
            returning id
            """, new MapSqlParameterSource("name", name), Long.class);

        if (id == null) {
            throw new IllegalStateException("Filter id was not returned");
        }

        return id;
    }
}
