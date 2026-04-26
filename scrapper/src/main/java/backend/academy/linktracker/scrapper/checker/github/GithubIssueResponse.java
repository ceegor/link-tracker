package backend.academy.linktracker.scrapper.checker.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GithubIssueResponse(
        @Nullable String title,
        @Nullable String body,
        @Nullable Instant created_at,
        @Nullable GithubUserResponse user,
        @Nullable PullRequestMarker pull_request) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PullRequestMarker(@Nullable String url) {}
}
