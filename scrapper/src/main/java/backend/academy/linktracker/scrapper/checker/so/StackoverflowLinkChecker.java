package backend.academy.linktracker.scrapper.checker.so;

import backend.academy.linktracker.scrapper.checker.LinkChecker;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class StackoverflowLinkChecker implements LinkChecker {

    private final RestClient client;
    private final StackoverflowClientConfiguration.StackoverflowAuth auth;

    public StackoverflowLinkChecker(
            RestClient stackoverflowRestClient, StackoverflowClientConfiguration.StackoverflowAuth auth) {
        this.client = stackoverflowRestClient;
        this.auth = auth;
    }

    @Override
    public boolean supports(URI url) {
        if (url.getHost() == null) return false;
        if (!url.getHost().toLowerCase().contains("stackoverflow.com")) return false;
        List<String> seg = pathSegments(url);
        return seg.size() >= 2 && "questions".equals(seg.get(0)) && seg.get(1).matches("\\d+");
    }

    @Override
    public Instant fetchLastUpdated(URI url) {
        List<String> seg = pathSegments(url);
        String id = seg.get(1);

        SoQuestionsResponse resp = client.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/questions/{id}")
                        .queryParam("site", "stackoverflow")
                        .queryParam("key", auth.key())
                        .queryParam("access_token", auth.accessToken())
                        .build(id))
                .retrieve()
                .body(SoQuestionsResponse.class);

        if (resp == null
                || resp.items() == null
                || resp.items().isEmpty()
                || resp.items().get(0).lastActivityDate() == null) {
            return Instant.EPOCH;
        }

        return Instant.ofEpochSecond(resp.items().get(0).lastActivityDate());
    }

    private static List<String> pathSegments(URI url) {
        String p = url.getPath() == null ? "" : url.getPath();
        return java.util.Arrays.stream(p.split("/")).filter(s -> !s.isBlank()).toList();
    }
}
