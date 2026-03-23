package backend.academy.linktracker.bot.scrapper;

import backend.academy.linktracker.bot.scrapper.dto.ApiErrorResponse;
import org.jspecify.annotations.Nullable;

public class ScrapperClientException extends RuntimeException {

    private final int statusCode;
    private final @Nullable ApiErrorResponse error;

    public ScrapperClientException(int statusCode, @Nullable ApiErrorResponse error, Throwable cause) {
        super("Scrapper API error: " + statusCode, cause);
        this.statusCode = statusCode;
        this.error = error;
    }

    public int statusCode() {
        return statusCode;
    }

    public @Nullable ApiErrorResponse error() {
        return error;
    }
}
