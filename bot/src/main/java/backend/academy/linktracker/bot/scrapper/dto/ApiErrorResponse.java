package backend.academy.linktracker.bot.scrapper.dto;

import backend.academy.linktracker.bot.util.Lists;
import java.util.List;

public record ApiErrorResponse(
        String description, String code, String exceptionName, String exceptionMessage, List<String> stacktrace) {
    public ApiErrorResponse {
        stacktrace = Lists.copyOrEmpty(stacktrace);
    }
}
