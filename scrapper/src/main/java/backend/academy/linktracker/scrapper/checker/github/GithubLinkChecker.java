package backend.academy.linktracker.scrapper.checker.github;

import backend.academy.linktracker.scrapper.checker.LinkChecker;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.net.URI;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@Component
public class GithubLinkChecker implements LinkChecker {

    private final RestClient client;

    public GithubLinkChecker(RestClient githubRestClient) {
        this.client = githubRestClient;
    }

    @Override
    public boolean supports(URI url) {
        return "github.com".equalsIgnoreCase(url.getHost()) && pathSegments(url).size() >= 2;
    }

    @Override
    public Instant fetchLastUpdated(URI url) {
        List<String> seg = pathSegments(url);
        String owner = seg.get(0);
        String repo = seg.get(1);

        GithubRepoResponse resp = client.get()
            .uri("/repos/{owner}/{repo}", owner, repo)
            .retrieve()
            .body(GithubRepoResponse.class);

        if (resp == null) {
            throw new IllegalStateException("Github response is null");
        }

        if (resp.pushed_at() != null) return resp.pushed_at();
        if (resp.updated_at() != null) return resp.updated_at();
        return Instant.EPOCH;
    }

    private static List<String> pathSegments(URI url) {
        String p = url.getPath() == null ? "" : url.getPath();
        return Arrays.stream(p.split("/"))
            .filter(s -> !s.isBlank())
            .toList();
    }
}
