package backend.academy.linktracker.bot.api.error;

import backend.academy.linktracker.bot.api.dto.ApiErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.util.Arrays;
import java.util.List;

@Component
public class ApiErrorResponseFactory {

    public static final int STACKTRACE_LIMIT = 30;

    public ApiErrorResponse build(HttpStatus status, String description, Exception ex) {
        return new ApiErrorResponse(
            description,
            String.valueOf(status.value()),
            ex.getClass().getName(),
            ex.getMessage(),
            stacktrace(ex)
        );
    }

    private static List<String> stacktrace(Exception ex) {
        return Arrays.stream(ex.getStackTrace())
            .limit(STACKTRACE_LIMIT)
            .map(StackTraceElement::toString)
            .toList();
    }
}
