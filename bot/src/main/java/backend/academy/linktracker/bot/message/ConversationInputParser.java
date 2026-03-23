package backend.academy.linktracker.bot.message;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;

public final class ConversationInputParser {

    private ConversationInputParser() {}

    public static @Nullable URI parseSupportedUri(@Nullable String text) {
        if (text == null) {
            return null;
        }

        try {
            URI uri = URI.create(text.trim());

            String scheme = uri.getScheme();
            String host = uri.getHost();

            if (scheme == null || host == null) {
                return null;
            }

            boolean httpScheme = scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https");
            boolean supportedHost = host.equalsIgnoreCase("github.com")
                    || host.equalsIgnoreCase("stackoverflow.com")
                    || host.endsWith(".stackoverflow.com");

            if (!httpScheme || !supportedHost) {
                return null;
            }

            return uri;
        } catch (Exception ex) {
            return null;
        }
    }

    public static List<String> parseListOrEmpty(@Nullable String text, String skipCommand) {
        if (text == null) {
            return List.of();
        }

        String trimmed = text.trim();
        if (trimmed.isBlank() || trimmed.equalsIgnoreCase(skipCommand)) {
            return List.of();
        }

        return Arrays.stream(trimmed.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    public static String commandToken(@Nullable String text) {
        if (text == null) {
            return "";
        }

        String trimmed = text.trim();
        if (!trimmed.startsWith("/")) {
            return "";
        }

        int space = trimmed.indexOf(' ');
        String token = (space >= 0) ? trimmed.substring(0, space) : trimmed;

        int at = token.indexOf('@');
        if (at >= 0) {
            token = token.substring(0, at);
        }

        return token;
    }
}
