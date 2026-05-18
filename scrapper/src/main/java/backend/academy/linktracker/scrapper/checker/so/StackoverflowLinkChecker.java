package backend.academy.linktracker.scrapper.checker.so;

import backend.academy.linktracker.scrapper.checker.DetectedLinkUpdate;
import backend.academy.linktracker.scrapper.checker.LinkCheckResult;
import backend.academy.linktracker.scrapper.checker.LinkChecker;
import backend.academy.linktracker.scrapper.configuration.resilience.ExternalHttpExecutor;
import java.net.URI;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class StackoverflowLinkChecker implements LinkChecker {

    private final RestClient client;
    private final StackoverflowClientConfiguration.StackoverflowAuth auth;
    private final ExternalHttpExecutor httpExecutor;

    public StackoverflowLinkChecker(
            RestClient stackoverflowRestClient, StackoverflowClientConfiguration.StackoverflowAuth auth) {
        this(stackoverflowRestClient, auth, ExternalHttpExecutor.noop());
    }

    @Autowired
    public StackoverflowLinkChecker(
            RestClient stackoverflowRestClient,
            StackoverflowClientConfiguration.StackoverflowAuth auth,
            ExternalHttpExecutor httpExecutor) {
        this.client = stackoverflowRestClient;
        this.auth = auth;
        this.httpExecutor = httpExecutor;
    }

    @Override
    public boolean supports(URI url) {
        if (url.getHost() == null) return false;
        if (!url.getHost().toLowerCase().contains("stackoverflow.com")) return false;
        List<String> seg = pathSegments(url);
        return seg.size() >= 2 && "questions".equals(seg.get(0)) && seg.get(1).matches("\\d+");
    }

    @Override
    public LinkCheckResult check(URI url, @Nullable Instant lastSeenAt) {
        return httpExecutor.execute("stackoverflow", () -> doCheck(url, lastSeenAt));
    }

    private LinkCheckResult doCheck(URI url, @Nullable Instant lastSeenAt) {
        List<String> seg = pathSegments(url);
        String questionId = seg.get(1);

        SoQuestionDetailsResponse questionResponse = client.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/questions/{id}")
                        .queryParam("site", "stackoverflow")
                        .queryParam("filter", "default")
                        .queryParam("key", auth.key())
                        .queryParam("access_token", auth.accessToken())
                        .build(questionId))
                .retrieve()
                .body(SoQuestionDetailsResponse.class);

        SoAnswersResponse answersResponse = client.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/questions/{id}/answers")
                        .queryParam("site", "stackoverflow")
                        .queryParam("filter", "withbody")
                        .queryParam("sort", "creation")
                        .queryParam("order", "desc")
                        .queryParam("key", auth.key())
                        .queryParam("access_token", auth.accessToken())
                        .build(questionId))
                .retrieve()
                .body(SoAnswersResponse.class);

        SoCommentsResponse commentsResponse = client.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/questions/{id}/comments")
                        .queryParam("site", "stackoverflow")
                        .queryParam("filter", "withbody")
                        .queryParam("sort", "creation")
                        .queryParam("order", "desc")
                        .queryParam("key", auth.key())
                        .queryParam("access_token", auth.accessToken())
                        .build(questionId))
                .retrieve()
                .body(SoCommentsResponse.class);

        String questionTitle = extractQuestionTitle(questionResponse);

        List<DetectedLinkUpdate> answerUpdates = answersResponse == null
                ? List.of()
                : answersResponse.items().stream()
                        .filter(item -> item.creationDate() != null)
                        .filter(item -> lastSeenAt == null
                                || Instant.ofEpochSecond(item.creationDate()).isAfter(lastSeenAt))
                        .sorted(Comparator.comparing(item -> Instant.ofEpochSecond(item.creationDate())))
                        .map(item -> new DetectedLinkUpdate(
                                "Новый ответ",
                                questionTitle,
                                item.owner() != null && item.owner().displayName() != null
                                        ? item.owner().displayName()
                                        : "unknown",
                                Instant.ofEpochSecond(item.creationDate()),
                                item.body()))
                        .toList();

        List<DetectedLinkUpdate> commentUpdates = commentsResponse == null
                ? List.of()
                : commentsResponse.items().stream()
                        .filter(item -> item.creationDate() != null)
                        .filter(item -> lastSeenAt == null
                                || Instant.ofEpochSecond(item.creationDate()).isAfter(lastSeenAt))
                        .sorted(Comparator.comparing(item -> Instant.ofEpochSecond(item.creationDate())))
                        .map(item -> new DetectedLinkUpdate(
                                "Новый комментарий",
                                questionTitle,
                                item.owner() != null && item.owner().displayName() != null
                                        ? item.owner().displayName()
                                        : "unknown",
                                Instant.ofEpochSecond(item.creationDate()),
                                item.body()))
                        .toList();

        List<DetectedLinkUpdate> updates = java.util.stream.Stream.concat(
                        answerUpdates.stream(), commentUpdates.stream())
                .sorted(Comparator.comparing(DetectedLinkUpdate::createdAt))
                .toList();

        Instant newestQuestionActivity = extractQuestionLastActivity(questionResponse);
        Instant newestAnswerActivity = answersResponse == null
                ? null
                : answersResponse.items().stream()
                        .map(SoAnswersResponse.Item::lastActivityDate)
                        .filter(java.util.Objects::nonNull)
                        .map(Instant::ofEpochSecond)
                        .max(Comparator.naturalOrder())
                        .orElse(null);

        Instant newestCommentActivity = commentsResponse == null
                ? null
                : commentsResponse.items().stream()
                        .map(SoCommentsResponse.Item::creationDate)
                        .filter(java.util.Objects::nonNull)
                        .map(Instant::ofEpochSecond)
                        .max(Comparator.naturalOrder())
                        .orElse(null);

        Instant newestSeen = java.util.stream.Stream.of(
                        newestQuestionActivity, newestAnswerActivity, newestCommentActivity)
                .filter(java.util.Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(lastSeenAt != null ? lastSeenAt : Instant.EPOCH);

        if (lastSeenAt != null && newestSeen.isBefore(lastSeenAt)) {
            newestSeen = lastSeenAt;
        }

        return new LinkCheckResult(newestSeen, updates);
    }

    private static String extractQuestionTitle(@Nullable SoQuestionDetailsResponse response) {
        if (response == null || response.items().isEmpty()) {
            return "StackOverflow question";
        }

        String title = response.items().getFirst().title();
        return title == null || title.isBlank() ? "StackOverflow question" : title;
    }

    private static @Nullable Instant extractQuestionLastActivity(@Nullable SoQuestionDetailsResponse response) {
        if (response == null || response.items().isEmpty()) {
            return null;
        }

        Long lastActivityDate = response.items().getFirst().lastActivityDate();
        return lastActivityDate == null ? null : Instant.ofEpochSecond(lastActivityDate);
    }

    private static List<String> pathSegments(URI url) {
        String p = url.getPath() == null ? "" : url.getPath();
        return java.util.Arrays.stream(p.split("/")).filter(s -> !s.isBlank()).toList();
    }
}
