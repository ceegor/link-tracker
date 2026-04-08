package backend.academy.linktracker.scrapper.util;

import org.jspecify.annotations.Nullable;

public final class PreviewUtils {

    private static final int MAX_PREVIEW_LENGTH = 200;
    private static final String HTML_TAGS_REGEX = "<[^>]*>";
    private static final String WHITESPACE_REGEX = "\\s+";

    private PreviewUtils() {}

    public static String normalizePreview(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return "-";
        }

        String normalized = value.replaceAll(HTML_TAGS_REGEX, " ")
                .replaceAll(WHITESPACE_REGEX, " ")
                .trim();

        if (normalized.isEmpty()) {
            return "-";
        }

        return normalized.length() <= MAX_PREVIEW_LENGTH ? normalized : normalized.substring(0, MAX_PREVIEW_LENGTH);
    }
}
