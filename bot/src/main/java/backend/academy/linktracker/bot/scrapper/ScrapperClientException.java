package backend.academy.linktracker.bot.scrapper;

import backend.academy.linktracker.bot.scrapper.dto.ApiErrorResponse;

public class ScrapperClientException extends RuntimeException {

    private final int statusCode;
    private final ApiErrorResponse error;

    public ScrapperClientException(int statusCode, ApiErrorResponse error, Throwable cause) {
        super("Scrapper API error: " + statusCode, cause);
        this.statusCode = statusCode;
        this.error = error;
    }

    public int statusCode() {
        return statusCode;
    }

    public ApiErrorResponse error() {
        return error;
    }
}
