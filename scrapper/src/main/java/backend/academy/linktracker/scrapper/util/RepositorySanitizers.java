package backend.academy.linktracker.scrapper.util;

import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class RepositorySanitizers {

    public String sanitizeName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Tag name must not be blank");
        }
        return value.trim();
    }

    public List<Long> sanitizeIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        return ids.stream().filter(id -> id != null && id > 0).distinct().toList();
    }
}
