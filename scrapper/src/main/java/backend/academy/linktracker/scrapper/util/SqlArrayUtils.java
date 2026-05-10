package backend.academy.linktracker.scrapper.util;

import java.sql.Array;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

public final class SqlArrayUtils {

    private SqlArrayUtils() {}

    public static List<Long> toLongList(Array array) throws SQLException {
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
