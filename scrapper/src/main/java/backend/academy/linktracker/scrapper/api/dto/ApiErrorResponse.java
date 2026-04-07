package backend.academy.linktracker.scrapper.api.dto;

import backend.academy.linktracker.scrapper.util.Lists;
import java.util.List;

public record ApiErrorResponse(
        String description, String code, String exceptionName, String exceptionMessage, List<String> stacktrace) {
    public ApiErrorResponse {
        stacktrace = Lists.copyOrEmpty(stacktrace);
    }
}
