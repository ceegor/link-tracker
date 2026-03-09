package backend.academy.linktracker.scrapper.checker.github;

import java.time.Instant;

public record GithubRepoResponse(Instant pushed_at, Instant updated_at) {
}
