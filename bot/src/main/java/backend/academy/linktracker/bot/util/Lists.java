package backend.academy.linktracker.bot.util;

import java.util.List;

public final class Lists {

    private Lists() {}

    public static <T> List<T> copyOrEmpty(List<T> items) {
        return items == null ? List.of() : List.copyOf(items);
    }
}
