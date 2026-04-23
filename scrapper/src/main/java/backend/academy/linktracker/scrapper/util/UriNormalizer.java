package backend.academy.linktracker.scrapper.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class UriNormalizer {

    public URI normalize(URI uri) {
        if (uri == null) {
            throw new IllegalArgumentException("Link must not be null");
        }
        if (uri.getScheme() == null || uri.getHost() == null) {
            throw new IllegalArgumentException("Link must be absolute");
        }

        String path = normalizePath(uri.getPath());

        try {
            return new URI(
                    uri.getScheme().toLowerCase(Locale.ROOT),
                    uri.getUserInfo(),
                    uri.getHost().toLowerCase(Locale.ROOT),
                    uri.getPort(),
                    path,
                    uri.getQuery(),
                    null);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid link: " + uri, e);
        }
    }

    private String normalizePath(String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        if (path.length() > 1 && path.endsWith("/")) {
            return path.substring(0, path.length() - 1);
        }
        return path;
    }
}
