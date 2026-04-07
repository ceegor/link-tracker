package backend.academy.linktracker.scrapper.api.controller;

import backend.academy.linktracker.scrapper.api.dto.ApiErrorResponse;
import backend.academy.linktracker.scrapper.domain.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.InvalidTagAssignmentException;
import backend.academy.linktracker.scrapper.domain.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.scrapper.domain.exception.LinkNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.TagAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.TagNotFoundException;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({
        ChatAlreadyExistsException.class,
        LinkAlreadyTrackedException.class,
        TagAlreadyExistsException.class
    })
    public ResponseEntity<ApiErrorResponse> handleConflict(RuntimeException e) {
        return build(HttpStatus.CONFLICT, "Conflict", e);
    }

    @ExceptionHandler({ChatNotFoundException.class, LinkNotFoundException.class, TagNotFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleNotFound(RuntimeException e) {
        return build(HttpStatus.NOT_FOUND, "Not found", e);
    }

    @ExceptionHandler({
        MethodArgumentNotValidException.class,
        HttpMessageNotReadableException.class,
        IllegalArgumentException.class,
        InvalidTagAssignmentException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBadRequest(Exception e) {
        return build(HttpStatus.BAD_REQUEST, "Bad request", e);
    }

    private static ResponseEntity<ApiErrorResponse> build(HttpStatus status, String description, Exception e) {
        List<String> stack = Arrays.stream(e.getStackTrace())
                .limit(20)
                .map(StackTraceElement::toString)
                .toList();

        ApiErrorResponse body = new ApiErrorResponse(
                description, String.valueOf(status.value()), e.getClass().getName(), e.getMessage(), stack);

        return ResponseEntity.status(status).body(body);
    }
}
