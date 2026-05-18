package backend.academy.linktracker.scrapper.checker.github;

import backend.academy.linktracker.scrapper.checker.DetectedLinkUpdate;
import backend.academy.linktracker.scrapper.checker.LinkCheckResult;
import backend.academy.linktracker.scrapper.checker.LinkChecker;
import backend.academy.linktracker.scrapper.configuration.resilience.ExternalHttpExecutor;
import java.net.URI;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GithubLinkChecker implements LinkChecker {

    private final RestClient client;
    private final ExternalHttpExecutor httpExecutor;

    public GithubLinkChecker(RestClient githubRestClient) {
        this(githubRestClient, ExternalHttpExecutor.noop());
    }

    @Autowired
    public GithubLinkChecker(RestClient githubRestClient, ExternalHttpExecutor httpExecutor) {
        this.client = githubRestClient;
        this.httpExecutor = httpExecutor;
    }

    @Override
    public boolean supports(URI url) {
        return "github.com".equalsIgnoreCase(url.getHost()) && pathSegments(url).size() >= 2;
    }

    @Override
    public LinkCheckResult check(URI url, @Nullable Instant lastSeenAt) {
        return httpExecutor.execute("github", () -> doCheck(url, lastSeenAt));
    }

    private LinkCheckResult doCheck(URI url, @Nullable Instant lastSeenAt) {
        List<String> seg = pathSegments(url);
        String owner = seg.get(0);
        String repo = seg.get(1);

        GithubIssueResponse[] response = client.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/issues")
                        .queryParam("state", "all")
                        .queryParam("sort", "created")
                        .queryParam("direction", "desc")
                        .queryParam("per_page", 100)
                        .build(owner, repo))
                .retrieve()
                .body(GithubIssueResponse[].class);

        if (response == null) {
            throw new IllegalStateException("Github response is null");
        }

        List<GithubIssueResponse> items = Arrays.stream(response).toList();

        Instant newestSeen = items.stream()
                .map(GithubIssueResponse::created_at)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(lastSeenAt != null ? lastSeenAt : Instant.EPOCH);

        if (lastSeenAt != null && newestSeen.isBefore(lastSeenAt)) {
            newestSeen = lastSeenAt;
        }

        List<DetectedLinkUpdate> updates = items.stream()
                .filter(item -> item.created_at() != null)
                .filter(item -> lastSeenAt == null || item.created_at().isAfter(lastSeenAt))
                .sorted(Comparator.comparing(GithubIssueResponse::created_at))
                .map(item -> new DetectedLinkUpdate(
                        item.pull_request() != null ? "Новый PR" : "Новый Issue",
                        item.title(),
                        item.user() != null && item.user().login() != null
                                ? item.user().login()
                                : "unknown",
                        item.created_at(),
                        item.body()))
                .toList();

        return new LinkCheckResult(newestSeen, updates);
    }

    private static List<String> pathSegments(URI url) {
        String p = url.getPath() == null ? "" : url.getPath();
        return Arrays.stream(p.split("/")).filter(s -> !s.isBlank()).toList();
    }
}
