package backend.academy.linktracker.scrapper.util;

import java.net.URI;

public final class UriNormalizer {

    private UriNormalizer() {}

    public static URI normalize(URI uri) {
        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase() : "";
        String host = uri.getHost() != null ? uri.getHost().toLowerCase() : "";
        String path = uri.getPath();

        if (path != null && path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }

        try {
            return new URI(scheme, uri.getUserInfo(), host, uri.getPort(), path, uri.getQuery(), null);
        } catch (Exception e) {
            return URI.create(uri.toString().trim());
        }
    }
}
