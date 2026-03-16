package backend.academy.linktracker.scrapper.api.dto;

import java.util.List;

public record ApiErrorResponse(
        String description, String code, String exceptionName, String exceptionMessage, List<String> stacktrace) {
    public ApiErrorResponse {
        stacktrace = stacktrace == null ? List.of() : List.copyOf(stacktrace);
    }
}
